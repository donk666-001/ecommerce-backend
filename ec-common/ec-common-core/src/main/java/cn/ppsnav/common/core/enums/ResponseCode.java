package cn.ppsnav.common.core.enums;

import lombok.Getter;

/**
 * 统一响应码枚举
 */
@Getter
public enum ResponseCode {

    // 通用
    SUCCESS(200, "操作成功"),
    FAILED(500, "系统内部错误"),
    VALIDATE_FAILED(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无访问权限"),
    NOT_FOUND(404, "资源不存在"),

    // 用户
    USER_NOT_FOUND(401, "用户不存在"),
    USER_ALREADY_EXISTS(400, "用户名已存在"),
    USER_DISABLED(403, "账号已被禁用"),

    // 认证
    PASSWORD_ERROR(401, "用户名或密码错误"),
    TOKEN_INVALID(401, "Token 无效"),
    TOKEN_EXPIRED(401, "Token 已过期"),

    // 订单
    ORDER_NOT_FOUND(404, "订单不存在"),
    ORDER_STATUS_ERROR(400, "订单状态异常"),

    // 商品
    PRODUCT_NOT_FOUND(404, "商品不存在"),
    PRODUCT_STOCK_INSUFFICIENT(400, "商品库存不足"),

    // 支付
    PAYMENT_FAILED(400, "支付失败"),
    PAYMENT_NOT_FOUND(404, "支付记录不存在");

    /** HTTP 状态码 */
    private final int code;
    /** 用户友好描述 */
    private final String message;

    ResponseCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}