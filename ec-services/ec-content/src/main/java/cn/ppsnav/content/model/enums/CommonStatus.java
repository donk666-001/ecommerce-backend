package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum CommonStatus {
    DISABLED(0),
    ENABLED(1);

    private final int code;

    CommonStatus(int code) {
        this.code = code;
    }

    public static CommonStatus fromCode(Integer code) {
        for (CommonStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("不支持的状态值：" + code);
    }
}
