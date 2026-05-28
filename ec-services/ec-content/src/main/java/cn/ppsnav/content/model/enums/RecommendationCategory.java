package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum RecommendationCategory {
    DIET_THERAPY("diet_therapy", "食疗方案"),
    HEALTH_PLAN("health_plan", "养生方案"),
    SLEEP_MUSIC("sleep_music", "助眠音律"),
    TCM_COURSE("tcm_course", "中医课程"),
    MEDITATION("meditation", "冥想引导");

    private final String code;
    private final String desc;

    RecommendationCategory(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static RecommendationCategory fromCode(String code) {
        if (code == null) {
            return null;
        }
        for (RecommendationCategory value : values()) {
            if (value.code.equalsIgnoreCase(code)) {
                return value;
            }
        }
        throw new IllegalArgumentException("不支持的推荐分类：" + code);
    }

    public static String toText(String code) {
        RecommendationCategory value = fromCode(code);
        return value == null ? null : value.getDesc();
    }
}
