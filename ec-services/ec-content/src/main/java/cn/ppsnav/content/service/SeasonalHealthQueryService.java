package cn.ppsnav.content.service;

import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import cn.ppsnav.content.repository.DietTherapyRecipeRepository;
import cn.ppsnav.content.repository.SolarTermHealthContentRepository;
import cn.ppsnav.content.repository.SolarTermRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeasonalHealthQueryService {

    private final SolarTermRepository solarTermRepository;
    private final SolarTermHealthContentRepository healthContentRepository;
    private final DietTherapyRecipeRepository dietTherapyRecipeRepository;

    public CurrentSolarTermDataResponse getCurrentSolarTermData() {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermRepository.findCurrentTerm(now)
                .orElseThrow(() -> new IllegalStateException("当前时间未匹配到节气数据，请检查节气起止时间配置"));

        return buildResponse(term, now);
    }

    public CurrentSolarTermDataResponse getSolarTermDataByName(String termName) {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermRepository.findFirstByTermNameAndStatus(termName, 1)
                .orElseThrow(() -> new IllegalArgumentException("未查询到节气：" + termName));

        return buildResponse(term, now);
    }

    private CurrentSolarTermDataResponse buildResponse(SolarTerm term, LocalDateTime queryTime) {
        List<SolarTermHealthContent> healthContents = healthContentRepository
                .findBySolarTermIdOrderByContentTypeAscSortOrderAsc(term.getId());
        List<DietTherapyRecipe> recipes = dietTherapyRecipeRepository
                .findBySolarTermIdOrderByIdAsc(term.getId());

        return CurrentSolarTermDataResponse.of(term, healthContents, recipes, queryTime);
    }
}
