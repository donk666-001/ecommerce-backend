package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum PsychologicalScaleCode {
    SAS,
    SDS,
    PSS,
    CONSTITUTION;

    public static PsychologicalScaleCode fromCode(String code) {
        for (PsychologicalScaleCode value : values()) {
            if (value.name().equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的量表编码：" + code);
    }
}
