package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum MeditationContentCategory {
    SLEEP_RELIEF("sleep_relief", "睡前放松"),
    STRESS_RELIEF("stress_relief", "压力缓解"),
    BREATHING("breathing", "呼吸练习"),
    MINDFULNESS("mindfulness", "正念引导"),
    CONSTITUTION("constitution", "体质调理");

    private final String code;
    private final String desc;

    MeditationContentCategory(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MeditationContentCategory fromCode(String code) {
        if (code == null) return null;
        for (MeditationContentCategory value : values()) {
            if (value.code.equalsIgnoreCase(code)) return value;
        }
        throw new IllegalArgumentException("不支持的冥想内容分类：" + code);
    }
}
