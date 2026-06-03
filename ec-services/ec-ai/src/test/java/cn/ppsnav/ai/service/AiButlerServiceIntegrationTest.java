package cn.ppsnav.ai.service;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.model.entity.AiButlerSession;
import cn.ppsnav.ai.model.vo.butler.AiButlerMessageVO;
import cn.ppsnav.ai.model.vo.butler.AiButlerSessionVO;
import cn.ppsnav.ai.service.impl.AiButlerServiceImpl;
import cn.ppsnav.common.core.exception.BusinessException;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerServiceIntegrationTest {

    @Mock AiButlerSessionMapper sessionMapper;
    @Mock AiButlerMessageMapper messageMapper;
    @Mock AiButlerRequestMapper requestMapper;

    private AiButlerServiceImpl service;

    @BeforeAll
    static void initMybatisPlusLambdaCache() {
        Configuration config = new Configuration();

        MapperBuilderAssistant requestAssistant = new MapperBuilderAssistant(config, "");
        requestAssistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerRequestMapper");
        TableInfoHelper.initTableInfo(requestAssistant, AiButlerRequest.class);

        MapperBuilderAssistant messageAssistant = new MapperBuilderAssistant(config, "");
        messageAssistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerMessageMapper");
        TableInfoHelper.initTableInfo(messageAssistant, AiButlerMessage.class);

        MapperBuilderAssistant sessionAssistant = new MapperBuilderAssistant(config, "");
        sessionAssistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerSessionMapper");
        TableInfoHelper.initTableInfo(sessionAssistant, AiButlerSession.class);
    }

    @BeforeEach
    void setUp() {
        service = new AiButlerServiceImpl(sessionMapper, messageMapper, requestMapper);
    }

    @Test
    void createSession_withTitle_returnsSessionVO() {
        AiButlerSessionVO vo = service.createSession(1L, "养生咨询");

        assertThat(vo.getTitle()).isEqualTo("养生咨询");
        assertThat(vo.getStatus()).isEqualTo("ACTIVE");

        ArgumentCaptor<AiButlerSession> captor = ArgumentCaptor.forClass(AiButlerSession.class);
        verify(sessionMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getTitle()).isEqualTo("养生咨询");
    }

    @Test
    void createSession_blankTitle_defaultsToNewChat() {
        service.createSession(3L, "   ");

        ArgumentCaptor<AiButlerSession> captor = ArgumentCaptor.forClass(AiButlerSession.class);
        verify(sessionMapper).insert(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("新对话");
    }

    @Test
    void validateSessionOwnership_correctOwner_returnsSession() {
        AiButlerSession session = buildSession(10L, 5L);
        when(sessionMapper.selectById(10L)).thenReturn(session);

        AiButlerSession result = service.validateSessionOwnership(10L, 5L);
        assertThat(result).isEqualTo(session);
    }

    @Test
    void validateSessionOwnership_sessionNotFound_throwsBusinessException() {
        when(sessionMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> service.validateSessionOwnership(99L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("会话不存在");
    }

    @Test
    void validateSessionOwnership_wrongOwner_throwsForbidden() {
        AiButlerSession session = buildSession(10L, 5L);
        when(sessionMapper.selectById(10L)).thenReturn(session);

        assertThatThrownBy(() -> service.validateSessionOwnership(10L, 999L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("无权");
    }

    @Test
    void saveUserMessage_createsCompletedMessage() {
        AiButlerMessage message = service.saveUserMessage(1L, "req-1", "帮我分析睡眠");

        assertThat(message.getRole()).isEqualTo("USER");
        assertThat(message.getContentType()).isEqualTo("TEXT");
        assertThat(message.getStatus()).isEqualTo("COMPLETED");
        assertThat(message.getSessionId()).isEqualTo(1L);
    }

    @Test
    void createAssistantMessagePlaceholder_createsGeneratingMessage() {
        AiButlerMessage message = service.createAssistantMessagePlaceholder(1L, "req-1");

        assertThat(message.getRole()).isEqualTo("ASSISTANT");
        assertThat(message.getStatus()).isEqualTo("GENERATING");
    }

    @Test
    void listMessages_withOwnership_returnsChronologicalOrder() {
        AiButlerSession session = buildSession(10L, 1L);
        when(sessionMapper.selectById(10L)).thenReturn(session);

        AiButlerMessage older = buildMessage(1L, 10L, "USER", "你好");
        AiButlerMessage newer = buildMessage(2L, 10L, "ASSISTANT", "你好，有什么可以帮你的？");
        when(messageMapper.selectList(any())).thenReturn(List.of(newer, older));

        List<AiButlerMessageVO> result = service.listMessages(10L, 1L, null, 20);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getContent()).isEqualTo("你好");
        assertThat(result.get(1).getContent()).isEqualTo("你好，有什么可以帮你的？");
    }

    @Test
    void findExistingRequest_returnsRequestIfExists() {
        AiButlerRequest request = buildRequest("req-1", 1L, "RUNNING");
        when(requestMapper.selectByRequestId("req-1")).thenReturn(request);

        AiButlerRequest result = service.findExistingRequest("req-1");
        assertThat(result).isEqualTo(request);
    }

    @Test
    void createRequest_setsRunningStatus() {
        AiButlerRequest request = service.createRequest("req-new", 10L, 1L);

        assertThat(request.getStatus()).isEqualTo("RUNNING");
        assertThat(request.getSessionId()).isEqualTo(10L);
        assertThat(request.getUserId()).isEqualTo(1L);
        assertThat(request.getLastEventSeq()).isEqualTo(0L);
    }

    @Test
    void cancelRequest_running_becomesCancelled() {
        AiButlerRequest request = buildRequest("req-1", 1L, "RUNNING");
        when(requestMapper.selectByRequestId("req-1")).thenReturn(request);

        service.cancelRequest("req-1", 1L);

        verify(requestMapper).update(any());
    }

    @Test
    void cancelRequest_wrongUser_throwsBusinessException() {
        AiButlerRequest request = buildRequest("req-1", 1L, "RUNNING");
        when(requestMapper.selectByRequestId("req-1")).thenReturn(request);

        assertThatThrownBy(() -> service.cancelRequest("req-1", 999L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("无权取消");
    }

    @Test
    void updateSessionLastMessage_defaultTitle_usesExcerpt() {
        AiButlerSession session = buildSession(10L, 1L);
        when(sessionMapper.selectById(10L)).thenReturn(session);

        String longMessage = "帮我制定一个完整详细的30天养生饮食和运动计划方案";
        service.updateSessionLastMessage(10L, longMessage);

        assertThat(session.getTitle()).isEqualTo(longMessage.substring(0, 20) + "...");
    }

    @Test
    void updateSessionLastMessage_nonDefaultTitle_preservesTitle() {
        AiButlerSession session = buildSession(10L, 1L);
        session.setTitle("我的养生顾问");
        when(sessionMapper.selectById(10L)).thenReturn(session);

        service.updateSessionLastMessage(10L, "新的消息内容");

        assertThat(session.getTitle()).isEqualTo("我的养生顾问");
    }

    private AiButlerSession buildSession(Long id, Long userId) {
        AiButlerSession session = new AiButlerSession();
        session.setId(id);
        session.setUserId(userId);
        session.setTitle("新对话");
        session.setStatus("ACTIVE");
        session.setLastMessageAt(LocalDateTime.now());
        return session;
    }

    private AiButlerMessage buildMessage(Long id, Long sessionId, String role, String content) {
        AiButlerMessage message = new AiButlerMessage();
        message.setId(id);
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setStatus("COMPLETED");
        return message;
    }

    private AiButlerRequest buildRequest(String requestId, Long userId, String status) {
        AiButlerRequest request = new AiButlerRequest();
        request.setRequestId(requestId);
        request.setUserId(userId);
        request.setStatus(status);
        return request;
    }
}
