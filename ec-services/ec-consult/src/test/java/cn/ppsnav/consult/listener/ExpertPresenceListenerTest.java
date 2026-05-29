//package cn.ppsnav.consult.listener;
//
//import cn.ppsnav.api.expert.client.ExpertFeignClient;
//import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
//import cn.ppsnav.common.core.result.Result;
//import cn.ppsnav.consult.config.StompPrincipal;
//import cn.ppsnav.consult.model.vo.StompMessageFrame;
//import cn.ppsnav.consult.service.ExpertPresenceService;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.ArgumentCaptor;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//import org.springframework.messaging.simp.SimpMessagingTemplate;
//import org.springframework.web.socket.messaging.SessionConnectEvent;
//import org.springframework.web.socket.messaging.SessionDisconnectEvent;
//
//import java.security.Principal;
//import java.util.Map;
//
//import static org.assertj.core.api.Assertions.assertThat;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.ArgumentMatchers.anyString;
//import static org.mockito.Mockito.mock;
//import static org.mockito.Mockito.never;
//import static org.mockito.Mockito.verify;
//import static org.mockito.Mockito.when;
//
//@ExtendWith(MockitoExtension.class)
//class ExpertPresenceListenerTest {
//
//    @Mock private ExpertPresenceService presenceService;
//    @Mock private ExpertFeignClient expertFeignClient;
//    @Mock private SimpMessagingTemplate messagingTemplate;
//
//    private ExpertPresenceListener listener;
//
//    @BeforeEach
//    void setUp() {
//        listener = new ExpertPresenceListener(presenceService, expertFeignClient, messagingTemplate);
//    }
//
//    // ── onConnect ──────────────────────────────────────────────
//
//    @Test
//    void onConnect_nullPrincipal_skipsWithoutError() {
//        SessionConnectEvent event = mock(SessionConnectEvent.class);
//
//        listener.onConnect(event);
//
//        verify(presenceService, never()).markOnline(any());
//    }
//
//    @Test
//    void onConnect_expertNotFound_skipsGracefully() {
//        Principal principal = new StompPrincipal("100");
//        when(expertFeignClient.getExpertByUserId(100L)).thenReturn(Result.success(null));
//
//        listener.onConnect(connectEventFor(principal));
//
//        verify(presenceService, never()).markOnline(any());
//    }
//
//    @Test
//    void onConnect_success_marksOnlineAndBroadcasts() {
//        Principal principal = new StompPrincipal("100");
//        ExpertBasicDTO expert = new ExpertBasicDTO().setId(42L);
//        when(expertFeignClient.getExpertByUserId(100L)).thenReturn(Result.success(expert));
//        when(presenceService.markOnline(42L)).thenReturn(true);
//
//        listener.onConnect(connectEventFor(principal));
//
//        verify(presenceService).markOnline(42L);
//        ArgumentCaptor<StompMessageFrame> captor = ArgumentCaptor.forClass(StompMessageFrame.class);
//        verify(messagingTemplate).convertAndSend(
//                org.mockito.ArgumentMatchers.eq("/topic/expert.online.status"),
//                captor.capture());
//    }
//
//    @Test
//    void onConnect_feignException_skipsWithoutCrash() {
//        Principal principal = new StompPrincipal("100");
//        when(expertFeignClient.getExpertByUserId(100L)).thenThrow(new RuntimeException("ec-expert 不可达"));
//
//        listener.onConnect(connectEventFor(principal)); // 不应抛异常
//
//        verify(presenceService, never()).markOnline(any());
//    }
//
//    // ── onDisconnect ───────────────────────────────────────────
//
//    @Test
//    void onDisconnect_nullPrincipal_skipsWithoutError() {
//        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
//        when(event.getUser()).thenReturn(null);
//
//        listener.onDisconnect(event);
//
//        verify(presenceService, never()).markOffline(any());
//    }
//
//    @Test
//    void onDisconnect_usesCache_notFeign() {
//        Principal principal = new StompPrincipal("100");
//        ExpertBasicDTO expert = new ExpertBasicDTO().setId(42L);
//        when(expertFeignClient.getExpertByUserId(100L)).thenReturn(Result.success(expert));
//        when(presenceService.markOnline(42L)).thenReturn(true);
//
//        // populate cache via connect
//        listener.onConnect(connectEventFor(principal));
//
//        // now disconnect — should use cache, not Feign
//        SessionDisconnectEvent disconnectEvent = mock(SessionDisconnectEvent.class);
//        when(disconnectEvent.getUser()).thenReturn(principal);
//        when(presenceService.markOffline(42L)).thenReturn(true);
//
//        listener.onDisconnect(disconnectEvent);
//
//        // Feign called exactly once (during connect only, disconnect uses cache)
//        verify(expertFeignClient).getExpertByUserId(100L);
//        verify(presenceService).markOffline(42L);
//        // Broadcast sent twice: once for connect, once for disconnect
//        ArgumentCaptor<StompMessageFrame> captor = ArgumentCaptor.forClass(StompMessageFrame.class);
//        verify(messagingTemplate, org.mockito.Mockito.times(2)).convertAndSend(
//                org.mockito.ArgumentMatchers.eq("/topic/expert.online.status"),
//                captor.capture());
//    }
//
//    @Test
//    void onDisconnect_cacheMiss_skipsWithoutCrash() {
//        Principal principal = new StompPrincipal("999");
//        SessionDisconnectEvent event = mock(SessionDisconnectEvent.class);
//        when(event.getUser()).thenReturn(principal);
//
//        listener.onDisconnect(event);
//
//        verify(presenceService, never()).markOffline(any());
//        ArgumentCaptor<StompMessageFrame> captor2 = ArgumentCaptor.forClass(StompMessageFrame.class);
//        verify(messagingTemplate, never()).convertAndSend(anyString(), captor2.capture());
//    }
//
//    // ── Broadcast content ──────────────────────────────────────
//
//    @Test
//    @SuppressWarnings("unchecked")
//    void broadcast_sendsCorrectOnlineFrame() {
//        Principal principal = new StompPrincipal("100");
//        ExpertBasicDTO expert = new ExpertBasicDTO().setId(42L);
//        when(expertFeignClient.getExpertByUserId(100L)).thenReturn(Result.success(expert));
//        when(presenceService.markOnline(42L)).thenReturn(true);
//
//        listener.onConnect(connectEventFor(principal));
//
//        ArgumentCaptor<StompMessageFrame> captor = ArgumentCaptor.forClass(StompMessageFrame.class);
//        verify(messagingTemplate).convertAndSend(
//                org.mockito.ArgumentMatchers.eq("/topic/expert.online.status"),
//                captor.capture());
//
//        StompMessageFrame frame = captor.getValue();
//        assertThat(frame.getEvent()).isEqualTo("expert.online.status");
//        assertThat(frame.getSessionId()).isNull();
//        assertThat(frame.getTimestamp()).isNotNull();
//
//        Map<String, Object> data = (Map<String, Object>) frame.getData();
//        assertThat(data).containsEntry("expertId", 42L);
//        assertThat(data).containsEntry("online", true);
//    }
//
//    // ── helpers ────────────────────────────────────────────────
//
//    /** Create a real SessionConnectEvent with proper STOMP headers so the listener can read the Principal. */
//    private SessionConnectEvent connectEventFor(Principal user) {
//        org.springframework.messaging.simp.stomp.StompHeaderAccessor accessor =
//                org.springframework.messaging.simp.stomp.StompHeaderAccessor.create(
//                        org.springframework.messaging.simp.stomp.StompCommand.CONNECT);
//        accessor.setUser(user);
//        org.springframework.messaging.Message<byte[]> msg =
//                org.springframework.messaging.support.MessageBuilder.createMessage(
//                        new byte[0], accessor.getMessageHeaders());
//        return new SessionConnectEvent(this, msg);
//    }
//}
