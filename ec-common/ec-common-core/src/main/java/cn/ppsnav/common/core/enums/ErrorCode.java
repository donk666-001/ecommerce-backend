package cn.ppsnav.common.core.enums;

import lombok.Getter;

@Getter
public enum ErrorCode {

    // 通用
    SUCCESS(200, "操作成功"),
    FAILED(500, "系统内部错误"),
    VALIDATE_FAILED(400, "参数校验失败"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无访问权限"),
    NOT_FOUND(404, "资源不存在"),

    // 用户 (1000-1099)
    USER_NOT_FOUND(1001, "用户不存在"),
    USER_ALREADY_EXISTS(1002, "用户名已存在"),
    USER_DISABLED(1003, "账号已被禁用"),

    // 认证 (1100-1199)
    PASSWORD_ERROR(1101, "用户名或密码错误"),
    TOKEN_INVALID(1102, "Token 无效"),
    TOKEN_EXPIRED(1103, "Token 已过期"),

    // 订单 (2000-2099)
    ORDER_NOT_FOUND(2001, "订单不存在"),
    ORDER_STATUS_ERROR(2002, "订单状态异常"),

    // 商品 (2100-2199)
    PRODUCT_NOT_FOUND(2101, "商品不存在"),
    PRODUCT_STOCK_INSUFFICIENT(2102, "商品库存不足"),

    // 支付 (2200-2299)
    PAYMENT_FAILED(2201, "支付失败"),
    PAYMENT_NOT_FOUND(2202, "支付记录不存在");

    private final int code;
    private final String message;

    ErrorCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}