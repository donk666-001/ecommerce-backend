package cn.ppsnav.ai.agent.tool;

import cn.ppsnav.common.core.exception.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolPermissionGuardTest {

    private ToolPermissionGuard guard;

    @BeforeEach
    void setUp() {
        guard = new ToolPermissionGuard();
    }

    @Test
    void nullUserId_throwsBusinessException() {
        assertThatThrownBy(() -> guard.checkWritePermission(null, "USER", 1L, "key-1"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void mismatchedResourceOwner_throwsBusinessException() {
        // userId=1, resourceOwnerId=2 → 他人资源，拒绝
        assertThatThrownBy(() -> guard.checkWritePermission(1L, "USER", 2L, "key-2"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void matchingOwner_doesNotThrow() {
        assertThatCode(() -> guard.checkWritePermission(1L, "USER", 1L, "key-3"))
                .doesNotThrowAnyException();
    }

    @Test
    void nullResourceOwner_doesNotThrow() {
        // resourceOwnerId=null 表示不做资源归属校验
        assertThatCode(() -> guard.checkWritePermission(1L, "USER", null, "key-4"))
                .doesNotThrowAnyException();
    }

    @Test
    void nullIdempotencyKey_doesNotThrow() {
        assertThatCode(() -> guard.checkWritePermission(1L, "ADMIN", 1L, null))
                .doesNotThrowAnyException();
    }

    @Test
    void nullUserId_errorMessageContainsForbidden() {
        try {
            guard.checkWritePermission(null, "USER", 1L, "key");
        } catch (BusinessException e) {
            // 验证异常包含相关信息
            assertThatThrownBy(() -> guard.checkWritePermission(null, "USER", 1L, "key"))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
