package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.DietTherapyRecipeMapper;
import cn.ppsnav.content.mapper.SolarTermHealthContentMapper;
import cn.ppsnav.content.mapper.SolarTermMapper;
import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import cn.ppsnav.content.model.vo.CurrentSolarTermVO;
import cn.ppsnav.content.service.SeasonalHealthQueryService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeasonalHealthQueryServiceImpl implements SeasonalHealthQueryService {

    private final SolarTermMapper solarTermMapper;
    private final SolarTermHealthContentMapper healthContentMapper;
    private final DietTherapyRecipeMapper dietTherapyRecipeMapper;

    @Override
    public CurrentSolarTermVO getCurrentSolarTermData() {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermMapper.selectOne(new LambdaQueryWrapper<SolarTerm>()
                .eq(SolarTerm::getStatus, 1)
                .le(SolarTerm::getStartTime, now)
                .ge(SolarTerm::getEndTime, now)
                .orderByAsc(SolarTerm::getTermNo)
                .last("LIMIT 1"));
        if (term == null) {
            throw new IllegalStateException("当前时间未匹配到节气数据，请检查节气起止时间配置");
        }
        return buildResponse(term, now);
    }

    @Override
    public CurrentSolarTermVO getSolarTermDataByName(String termName) {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermMapper.selectOne(new LambdaQueryWrapper<SolarTerm>()
                .eq(SolarTerm::getTermName, termName)
                .eq(SolarTerm::getStatus, 1)
                .last("LIMIT 1"));
        if (term == null) {
            throw new IllegalArgumentException("未查询到节气：" + termName);
        }
        return buildResponse(term, now);
    }

    private CurrentSolarTermVO buildResponse(SolarTerm term, LocalDateTime queryTime) {
        List<SolarTermHealthContent> healthContents = healthContentMapper.selectList(new LambdaQueryWrapper<SolarTermHealthContent>()
                .eq(SolarTermHealthContent::getSolarTermId, term.getId())
                .orderByAsc(SolarTermHealthContent::getContentType)
                .orderByAsc(SolarTermHealthContent::getSortOrder));

        List<DietTherapyRecipe> recipes = dietTherapyRecipeMapper.selectList(new LambdaQueryWrapper<DietTherapyRecipe>()
                .eq(DietTherapyRecipe::getSolarTermId, term.getId())
                .orderByAsc(DietTherapyRecipe::getId));

        return CurrentSolarTermVO.of(term, healthContents, recipes, queryTime);
    }
}
