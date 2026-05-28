package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.MenstrualRecordMapper;
import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.mapper.SolarTermHealthContentMapper;
import cn.ppsnav.content.mapper.SolarTermMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleTestRecordMapper;
import cn.ppsnav.content.model.entity.MenstrualRecord;
import cn.ppsnav.content.model.entity.PsychologicalScaleTestRecord;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.SleepStageType;
import cn.ppsnav.content.model.vo.UserProfileVO;
import cn.ppsnav.content.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final SolarTermMapper solarTermMapper;
    private final SolarTermHealthContentMapper solarTermHealthContentMapper;
    private final PsychologicalScaleTestRecordMapper psychologicalScaleTestRecordMapper;
    private final MenstrualRecordMapper menstrualRecordMapper;
    private final SleepRecordMapper sleepRecordMapper;

    @Override
    public UserProfileVO getUserProfile(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        String constitution = getLatestConstitution(userId);
        String solarTerm = getCurrentSolarTermName();
        String menstrualPhase = getDominantMenstrualPhase(userId);
        String sleepType = getSleepType(userId);

        List<String> tags = buildTags(constitution, solarTerm, menstrualPhase, sleepType);
        List<UserProfileVO.RecommendationVO> recommendations = buildRecommendations(constitution, solarTerm, menstrualPhase, sleepType);
        String title = String.join(" · ", List.of(constitution, solarTerm, menstrualPhase, sleepType));

        return UserProfileVO.builder()
                .userId(userId)
                .profileTitle(title)
                .profileTags(tags)
                .summary(UserProfileVO.SummaryVO.builder()
                        .constitution(constitution)
                        .solarTerm(solarTerm)
                        .menstrualPhase(menstrualPhase)
                        .sleepType(sleepType)
                        .build())
                .recommendations(recommendations)
                .build();
    }

    private String getLatestConstitution(Long userId) {
        PsychologicalScaleTestRecord record = psychologicalScaleTestRecordMapper.selectOne(new LambdaQueryWrapper<PsychologicalScaleTestRecord>()
                .eq(PsychologicalScaleTestRecord::getUserId, userId)
                .eq(PsychologicalScaleTestRecord::getScaleCode, "CONSTITUTION")
                .orderByDesc(PsychologicalScaleTestRecord::getTestDate)
                .last("LIMIT 1"));
        if (record == null) {
            return "未测试体质";
        }
        String json = record.getResultJson();
        if (json != null && json.contains("primaryConstitutionName")) {
            int idx = json.indexOf("primaryConstitutionName");
            String sub = json.substring(idx);
            int colon = sub.indexOf(':');
            int quote1 = sub.indexOf('"', colon + 1);
            int quote2 = sub.indexOf('"', quote1 + 1);
            if (quote1 >= 0 && quote2 > quote1) {
                return sub.substring(quote1 + 1, quote2);
            }
        }
        return "未测试体质";
    }

    private String getCurrentSolarTermName() {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermMapper.selectOne(new LambdaQueryWrapper<SolarTerm>()
                .eq(SolarTerm::getStatus, 1)
                .le(SolarTerm::getStartTime, now)
                .ge(SolarTerm::getEndTime, now)
                .orderByDesc(SolarTerm::getStartTime)
                .last("LIMIT 1"));
        return term == null ? "当前节气" : term.getTermName();
    }

    private String getDominantMenstrualPhase(Long userId) {
        List<MenstrualRecord> records = menstrualRecordMapper.selectList(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, userId)
                .orderByDesc(MenstrualRecord::getRecordDate)
                .last("LIMIT 30"));
        if (records.isEmpty()) {
            return "未记录经期";
        }
        Map<Integer, Long> counts = records.stream().collect(Collectors.groupingBy(MenstrualRecord::getCyclePhase, Collectors.counting()));
        Integer phase = counts.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(null);
        return phase == null ? "未记录经期" : MenstrualCyclePhase.toText(phase);
    }

    private String getSleepType(Long userId) {
        List<SleepRecord> records = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .orderByDesc(SleepRecord::getRecordDate)
                .orderByDesc(SleepRecord::getSleepTime)
                .last("LIMIT 30"));
        if (records.isEmpty()) {
            return "未记录睡眠";
        }
        double avg = records.stream().mapToInt(SleepRecord::getSleepMinutes).average().orElse(0);
        long deepCount = records.stream().filter(r -> "deep".equalsIgnoreCase(r.getSleepStage())).count();
        long remCount = records.stream().filter(r -> "rem".equalsIgnoreCase(r.getSleepStage())).count();
        long coreCount = records.stream().filter(r -> "core".equalsIgnoreCase(r.getSleepStage())).count();
        long awakeCount = records.stream().filter(r -> "awake".equalsIgnoreCase(r.getSleepStage())).count();

        if (avg < 360 || awakeCount > coreCount) return "浅睡型";
        if (deepCount >= remCount && deepCount >= coreCount) return "深睡型";
        if (remCount > deepCount && remCount > coreCount) return "梦境活跃型";
        return "均衡型";
    }

    private List<String> buildTags(String constitution, String solarTerm, String menstrualPhase, String sleepType) {
        List<String> tags = new ArrayList<>();
        tags.add(constitution);
        tags.add(solarTerm);
        tags.add(menstrualPhase);
        tags.add(sleepType);
        if (constitution.contains("阴虚")) tags.add("滋阴");
        if (constitution.contains("阳虚")) tags.add("温补");
        if (sleepType.contains("浅睡")) tags.add("睡眠改善");
        if (menstrualPhase.contains("黄体")) tags.add("经期养护");
        return tags.stream().distinct().toList();
    }

    private List<UserProfileVO.RecommendationVO> buildRecommendations(String constitution, String solarTerm, String menstrualPhase, String sleepType) {
        List<UserProfileVO.RecommendationVO> list = new ArrayList<>();
        list.add(UserProfileVO.RecommendationVO.builder()
                .type("constitution")
                .title(constitution + " 调理建议")
                .desc("根据体质特征匹配相应饮食与作息建议")
                .build());
        list.add(UserProfileVO.RecommendationVO.builder()
                .type("solar_term")
                .title(solarTerm + " 养生方案")
                .desc("结合当前节气生成节气养生内容")
                .build());
        list.add(UserProfileVO.RecommendationVO.builder()
                .type("menstrual")
                .title(menstrualPhase + " 养护提醒")
                .desc("结合最近经期记录，给出阶段性建议")
                .build());
        list.add(UserProfileVO.RecommendationVO.builder()
                .type("sleep")
                .title(sleepType + " 睡眠优化")
                .desc("结合最近睡眠数据，给出睡眠质量优化建议")
                .build());
        return list;
    }
}
