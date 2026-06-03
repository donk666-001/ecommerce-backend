package cn.ppsnav.ai.agent.tool;

import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.enums.ResponseCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 写操作 Tool 权限守卫（骨架）。
 * 首期所有 Tool 均为只读，不调用此守卫。
 * 未来新增写操作 Tool 时，必须先经过此守卫检查：
 *   userId 合法 -> 权限校验 -> 资源归属校验 -> 业务幂等键校验 -> 执行写操作
 */
@Slf4j
@Component
public class ToolPermissionGuard {

    /**
     * 校验写操作 Tool 执行前提条件
     *
     * @param userId        服务端注入的 userId（绝不来自模型）
     * @param requiredRole  所需权限（如 "USER"）
     * @param resourceOwnerId 目标资源所属用户 ID（校验资源归属）
     * @param idempotencyKey  业务幂等键（防重复写入）
     */
    public void checkWritePermission(Long userId, String requiredRole,
                                     Long resourceOwnerId, String idempotencyKey) {
        if (userId == null) {
            log.error("[ToolPermissionGuard] userId 为空，拒绝写操作");
            throw new BusinessException(ResponseCode.FORBIDDEN, "写操作 Tool 用户身份校验失败");
        }
        if (resourceOwnerId != null && !resourceOwnerId.equals(userId)) {
            log.error("[ToolPermissionGuard] 资源归属校验失败: userId={}, resourceOwnerId={}", userId, resourceOwnerId);
            throw new BusinessException(ResponseCode.FORBIDDEN, "无权操作他人资源");
        }
        // idempotencyKey 校验由具体 Tool 实现（此处为扩展点）
        log.debug("[ToolPermissionGuard] 写操作权限校验通过: userId={}, idempotencyKey={}", userId, idempotencyKey);
    }
}
