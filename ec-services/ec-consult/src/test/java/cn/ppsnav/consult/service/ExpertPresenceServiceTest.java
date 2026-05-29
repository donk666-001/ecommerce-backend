//package cn.ppsnav.consult.service;
//
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//
//import java.util.Set;
//
//import static org.assertj.core.api.Assertions.assertThat;
//
//class ExpertPresenceServiceTest {
//
//    private ExpertPresenceService service;
//
//    @BeforeEach
//    void setUp() {
//        service = new ExpertPresenceService();
//    }
//
//    @Test
//    void markOnline_addsExpertToOnlineSet() {
//        boolean first = service.markOnline(1L);
//        assertThat(first).isTrue();
//        assertThat(service.isOnline(1L)).isTrue();
//    }
//
//    @Test
//    void markOffline_removesExpertFromOnlineSet() {
//        service.markOnline(2L);
//        boolean last = service.markOffline(2L);
//        assertThat(last).isTrue();
//        assertThat(service.isOnline(2L)).isFalse();
//    }
//
//    @Test
//    void markOnline_isIdempotent() {
//        service.markOnline(3L);
//        boolean second = service.markOnline(3L);
//        assertThat(second).isFalse(); // 非首次连接，不广播
//        assertThat(service.getOnlineExpertIds()).hasSize(1);
//    }
//
//    @Test
//    void isOnline_returnsFalse_forUnknownExpert() {
//        assertThat(service.isOnline(999L)).isFalse();
//    }
//
//    @Test
//    void getOnlineExpertIds_returnsAllOnlineExperts() {
//        service.markOnline(10L);
//        service.markOnline(20L);
//        Set<Long> ids = service.getOnlineExpertIds();
//        assertThat(ids).containsExactlyInAnyOrder(10L, 20L);
//    }
//
//    @Test
//    void markOffline_unknownExpert_doesNotThrow() {
//        boolean last = service.markOffline(999L);
//        assertThat(last).isFalse();
//        assertThat(service.isOnline(999L)).isFalse();
//    }
//
//    @Test
//    void multiTab_sameExpert_onlyBroadcastsOnFirstAndLast() {
//        // Tab 1 连接
//        assertThat(service.markOnline(1L)).isTrue();
//        assertThat(service.isOnline(1L)).isTrue();
//        // Tab 2 连接（同一专家）
//        assertThat(service.markOnline(1L)).isFalse();
//        assertThat(service.isOnline(1L)).isTrue();
//        // Tab 1 关闭
//        assertThat(service.markOffline(1L)).isFalse();
//        assertThat(service.isOnline(1L)).isTrue(); // Tab 2 仍在
//        // Tab 2 关闭
//        assertThat(service.markOffline(1L)).isTrue();
//        assertThat(service.isOnline(1L)).isFalse();
//    }
//
//    @Test
//    void markOffline_extraCalls_handledGracefully() {
//        service.markOnline(5L);
//        service.markOffline(5L); // 正常下线
//        // 额外 markOffline（如网络异常导致的重复 DISCONNECT）
//        boolean extra = service.markOffline(5L);
//        assertThat(extra).isFalse();
//        assertThat(service.isOnline(5L)).isFalse();
//    }
//}
