package cn.ppsnav.payment.model.enums;

public enum PaymentStatus {
    PENDING(0, "待支付"),
    PAYING(1, "支付中"),
    PAID(2, "已支付"),
    CLOSED(3, "已关闭"),
    REFUNDED(4, "已退款");

    private final Integer code;
    private final String desc;

    PaymentStatus(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public Integer getCode() {
        return code;
    }

    public String getDesc() {
        return desc;
    }
}
