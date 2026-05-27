package cn.ppsnav.consult.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ExpertPresenceServiceTest {

    private ExpertPresenceService service;

    @BeforeEach
    void setUp() {
        service = new ExpertPresenceService();
    }

    @Test
    void markOnline_addsExpertToOnlineSet() {
        service.markOnline(1L);
        assertThat(service.isOnline(1L)).isTrue();
    }

    @Test
    void markOffline_removesExpertFromOnlineSet() {
        service.markOnline(2L);
        service.markOffline(2L);
        assertThat(service.isOnline(2L)).isFalse();
    }

    @Test
    void markOnline_isIdempotent() {
        service.markOnline(3L);
        service.markOnline(3L);
        assertThat(service.getOnlineExpertIds()).hasSize(1);
    }

    @Test
    void isOnline_returnsFalse_forUnknownExpert() {
        assertThat(service.isOnline(999L)).isFalse();
    }

    @Test
    void getOnlineExpertIds_returnsAllOnlineExperts() {
        service.markOnline(10L);
        service.markOnline(20L);
        Set<Long> ids = service.getOnlineExpertIds();
        assertThat(ids).containsExactlyInAnyOrder(10L, 20L);
    }

    @Test
    void markOffline_unknownExpert_doesNotThrow() {
        service.markOffline(999L); // 幂等，不抛异常
        assertThat(service.isOnline(999L)).isFalse();
    }
}
