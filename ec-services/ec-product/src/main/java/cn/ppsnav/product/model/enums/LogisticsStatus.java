package cn.ppsnav.product.model.enums;

/**
 * 物流状态枚举
 */
public enum LogisticsStatus {
    
    /** 待发货 */
    PENDING(0, "待发货"),
    
    /** 已发货 */
    SHIPPED(1, "已发货"),
    
    /** 运输中 */
    IN_TRANSIT(2, "运输中"),
    
    /** 已签收 */
    SIGNED(3, "已签收");
    
    private final Integer code;
    private final String description;
    
    LogisticsStatus(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    public Integer getCode() {
        return code;
    }
    
    public String getDescription() {
        return description;
    }
    
    /**
     * 根据状态码获取枚举
     */
    public static LogisticsStatus fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (LogisticsStatus status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的物流状态码: " + code);
    }
}
