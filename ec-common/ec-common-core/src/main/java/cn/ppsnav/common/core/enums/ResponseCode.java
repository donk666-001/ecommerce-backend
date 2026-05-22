package cn.ppsnav.common.core.enums;

import lombok.Getter;

/**
 * 统一响应码枚举
 * code: HTTP 状态码（用于日志和监控）
 * bizCode: 字符串业务码（写入响应体 code 字段）
 */
@Getter
public enum ResponseCode {

    // 通用
    SUCCESS(200, "SUCCESS", "操作成功"),
    FAILED(500, "SERVER_ERROR", "系统内部错误"),
    VALIDATE_FAILED(400, "PARAM_INVALID", "参数校验失败"),
    UNAUTHORIZED(401, "UNAUTHORIZED", "未登录或登录已过期"),
    FORBIDDEN(403, "AUTH_FORBIDDEN", "无访问权限"),
    NOT_FOUND(404, "NOT_FOUND", "资源不存在"),

    // 用户
    USER_NOT_FOUND(401, "AUTH_USER_NOT_FOUND", "用户不存在"),
    USER_ALREADY_EXISTS(400, "USER_ALREADY_EXISTS", "用户名已存在"),
    USER_DISABLED(403, "AUTH_USER_DISABLED", "账号已被禁用"),

    // 认证
    PASSWORD_ERROR(401, "AUTH_PASSWORD_WRONG", "用户名或密码错误"),
    TOKEN_INVALID(401, "AUTH_TOKEN_INVALID", "Token 无效"),
    TOKEN_EXPIRED(401, "AUTH_TOKEN_EXPIRED", "Token 已过期"),

    // 订单
    ORDER_NOT_FOUND(404, "ORDER_NOT_FOUND", "订单不存在"),
    ORDER_STATUS_ERROR(400, "ORDER_STATUS_ERROR", "订单状态异常"),

    // 商品
    PRODUCT_NOT_FOUND(404, "PRODUCT_NOT_FOUND", "商品不存在"),
    PRODUCT_STOCK_INSUFFICIENT(400, "PRODUCT_STOCK_INSUFFICIENT", "商品库存不足"),

    // 支付
    PAYMENT_FAILED(400, "PAYMENT_FAILED", "支付失败"),
    PAYMENT_NOT_FOUND(404, "PAYMENT_NOT_FOUND", "支付记录不存在");

    /** HTTP 状态码（用于日志/监控，不写入响应体） */
    private final int code;
    /** 字符串业务码（写入响应体 code 字段） */
    private final String bizCode;
    /** 用户友好描述 */
    private final String message;

    ResponseCode(int code, String bizCode, String message) {
        this.code = code;
        this.bizCode = bizCode;
        this.message = message;
    }
}