package cn.ppsnav.content.model.vo;

import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Data
@Builder
public class CurrentSolarTermVO {
    private LocalDateTime queryTime;
    private SolarTermVO solarTerm;
    private List<HealthContentVO> healthContents;
    private List<DietTherapyRecipeVO> dietTherapyRecipes;

    public static CurrentSolarTermVO of(
            SolarTerm term,
            List<SolarTermHealthContent> healthContents,
            List<DietTherapyRecipe> recipes,
            LocalDateTime queryTime
    ) {
        return CurrentSolarTermVO.builder()
                .queryTime(queryTime)
                .solarTerm(SolarTermVO.builder()
                        .id(term.getId())
                        .termNo(term.getTermNo())
                        .termName(term.getTermName())
                        .startTime(term.getStartTime())
                        .endTime(term.getEndTime())
                        .shortDesc(term.getShortDesc())
                        .longDesc(term.getLongDesc())
                        .build())
                .healthContents(healthContents.stream().map(c -> HealthContentVO.builder()
                        .id(c.getId())
                        .contentType(c.getContentType())
                        .contentTitle(c.getContentTitle())
                        .contentIcon(c.getContentIcon())
                        .contentText(c.getContentText())
                        .sortOrder(c.getSortOrder())
                        .build()).collect(Collectors.toList()))
                .dietTherapyRecipes(recipes.stream().map(r -> DietTherapyRecipeVO.builder()
                        .id(r.getId())
                        .foodName(r.getFoodName())
                        .propertyLevel(r.getPropertyLevel())
                        .effectText(r.getEffectText())
                        .usageNote(r.getUsageNote())
                        .build()).collect(Collectors.toList()))
                .build();
    }

    @Data
    @Builder
    public static class SolarTermVO {
        private Long id;
        private Integer termNo;
        private String termName;
        private LocalDateTime startTime;
        private LocalDateTime endTime;
        private String shortDesc;
        private String longDesc;
    }

    @Data
    @Builder
    public static class HealthContentVO {
        private Long id;
        private Integer contentType;
        private String contentTitle;
        private String contentIcon;
        private String contentText;
        private Integer sortOrder;
    }

    @Data
    @Builder
    public static class DietTherapyRecipeVO {
        private Long id;
        private String foodName;
        private Integer propertyLevel;
        private String effectText;
        private String usageNote;
    }
}
