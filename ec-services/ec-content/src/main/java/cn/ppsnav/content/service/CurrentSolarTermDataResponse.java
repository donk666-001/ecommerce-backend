package cn.ppsnav.content.service;

import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import lombok.Builder;
import lombok.Value;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Value
@Builder
public class CurrentSolarTermDataResponse {
    LocalDateTime queryTime;
    SolarTermVO solarTerm;
    List<HealthContentVO> healthContents;
    List<DietTherapyRecipeVO> dietTherapyRecipes;

    public static CurrentSolarTermDataResponse of(
            SolarTerm term,
            List<SolarTermHealthContent> healthContents,
            List<DietTherapyRecipe> recipes,
            LocalDateTime queryTime
    ) {
        return CurrentSolarTermDataResponse.builder()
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

    @Value
    @Builder
    public static class SolarTermVO {
        Long id;
        Integer termNo;
        String termName;
        LocalDateTime startTime;
        LocalDateTime endTime;
        String shortDesc;
        String longDesc;
    }

    @Value
    @Builder
    public static class HealthContentVO {
        Long id;
        Integer contentType;
        String contentTitle;
        String contentIcon;
        String contentText;
        Integer sortOrder;
    }

    @Value
    @Builder
    public static class DietTherapyRecipeVO {
        Long id;
        String foodName;
        Integer propertyLevel;
        String effectText;
        String usageNote;
    }
}
