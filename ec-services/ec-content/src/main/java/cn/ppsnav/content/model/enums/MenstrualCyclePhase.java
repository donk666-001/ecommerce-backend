package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum MenstrualCyclePhase {
    MENSTRUAL(1, "月经期"),
    FOLLICULAR(2, "卵泡期"),
    OVULATION(3, "排卵期"),
    LUTEAL(4, "黄体期");

    private final int code;
    private final String desc;

    MenstrualCyclePhase(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MenstrualCyclePhase fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (MenstrualCyclePhase phase : values()) {
            if (phase.code == code) {
                return phase;
            }
        }
        throw new IllegalArgumentException("不支持的经期阶段：" + code);
    }

    public static String toText(Integer code) {
        MenstrualCyclePhase phase = fromCode(code);
        return phase == null ? null : phase.getDesc();
    }
}
