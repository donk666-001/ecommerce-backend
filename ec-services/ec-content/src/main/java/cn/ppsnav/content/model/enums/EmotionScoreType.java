package cn.ppsnav.content.model.enums;

import lombok.Getter;

@Getter
public enum EmotionScoreType {
    VERY_BAD(1, "很差"),
    LOW(2, "低落"),
    CALM(3, "平静"),
    HAPPY(4, "愉悦"),
    EXCELLENT(5, "极佳");

    private final int score;
    private final String text;

    EmotionScoreType(int score, String text) {
        this.score = score;
        this.text = text;
    }

    public static EmotionScoreType fromScore(Integer score) {
        if (score == null) {
            return null;
        }
        for (EmotionScoreType type : values()) {
            if (type.score == score) {
                return type;
            }
        }
        throw new IllegalArgumentException("emotionScore 必须在 1~5 之间：" + score);
    }

    public static String toText(Integer score) {
        EmotionScoreType type = fromScore(score);
        return type == null ? null : type.getText();
    }

    public static String toAverageText(double avg) {
        if (avg <= 1) return VERY_BAD.getText();
        if (avg <= 2) return LOW.getText();
        if (avg <= 3) return CALM.getText();
        if (avg <= 4) return HAPPY.getText();
        return EXCELLENT.getText();
    }
}
