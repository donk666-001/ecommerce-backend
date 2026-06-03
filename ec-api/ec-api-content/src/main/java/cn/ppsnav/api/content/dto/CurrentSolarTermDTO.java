package cn.ppsnav.api.content.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class CurrentSolarTermDTO {
    private LocalDateTime queryTime;
    private SolarTermDTO solarTerm;
    private List<HealthContentDTO> healthContents;
    private List<DietTherapyRecipeDTO> dietTherapyRecipes;

    @Data
    public static class SolarTermDTO {
        private Long id;
        private Integer termNo;
        private String termName;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String shortDesc;
        private String longDesc;
    }

    @Data
    public static class HealthContentDTO {
        private Long id;
        private Integer contentType;
        private String contentTitle;
        private String contentIcon;
        private String contentText;
        private Integer sortOrder;
    }

    @Data
    public static class DietTherapyRecipeDTO {
        private Long id;
        private String foodName;
        private Integer propertyLevel;
        private String effectText;
        private String usageNote;
    }
}
