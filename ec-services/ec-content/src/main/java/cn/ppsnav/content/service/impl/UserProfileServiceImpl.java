package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.MenstrualRecordMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleTestRecordMapper;
import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.mapper.SolarTermMapper;
import cn.ppsnav.content.model.entity.MenstrualRecord;
import cn.ppsnav.content.model.entity.PsychologicalScaleTestRecord;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.SleepStageType;
import cn.ppsnav.content.model.vo.UserProfileVO;
import cn.ppsnav.content.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final SolarTermMapper solarTermMapper;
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
        if (record == null || record.getResultJson() == null) {
            return "未测试体质";
        }
        String json = record.getResultJson();
        if (json.contains("primaryConstitutionName")) {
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
        long deepCount = records.stream().filter(r -> SleepStageType.DEEP.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long remCount = records.stream().filter(r -> SleepStageType.REM.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long coreCount = records.stream().filter(r -> SleepStageType.CORE.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long awakeCount = records.stream().filter(r -> SleepStageType.AWAKE.getCode().equalsIgnoreCase(r.getSleepStage())).count();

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
        list.add(UserProfileVO.RecommendationVO.builder().type("constitution").title(constitution + " 调理建议").desc(buildConstitutionReason(constitution)).build());
        list.add(UserProfileVO.RecommendationVO.builder().type("solar_term").title(solarTerm + " 养生方案").desc(buildSolarTermReason(solarTerm)).build());
        list.add(UserProfileVO.RecommendationVO.builder().type("menstrual").title(menstrualPhase + " 养护提醒").desc(buildMenstrualReason(menstrualPhase)).build());
        list.add(UserProfileVO.RecommendationVO.builder().type("sleep").title(sleepType + " 睡眠优化").desc(buildSleepReason(sleepType)).build());
        return list;
    }

    private String buildConstitutionReason(String constitution) {
        if (constitution.contains("阴虚")) return "体质偏阴虚，优先推荐滋阴、少辛辣少熬夜的内容。";
        if (constitution.contains("阳虚")) return "体质偏阳虚，优先推荐温补、保暖、规律作息的内容。";
        return "基于最近一次体质测试结果生成调理建议。";
    }

    private String buildSolarTermReason(String solarTerm) {
        return "结合当前节气 " + solarTerm + " 生成养生内容，优先展示顺应时令的调养建议。";
    }

    private String buildMenstrualReason(String menstrualPhase) {
        if (menstrualPhase.contains("月经")) return "当前处于月经期，优先推荐温热饮食、补气养血与休息类内容。";
        if (menstrualPhase.contains("卵泡")) return "当前处于卵泡期，优先推荐恢复体力、均衡饮食与舒展运动内容。";
        if (menstrualPhase.contains("排卵")) return "当前处于排卵期，优先推荐疏肝解郁、适度运动与作息规律内容。";
        if (menstrualPhase.contains("黄体")) return "当前处于黄体期，优先推荐缓解不适、少寒凉与情绪管理内容。";
        return "基于最近经期记录生成阶段性养护建议。";
    }

    private String buildSleepReason(String sleepType) {
        if (sleepType.contains("浅睡")) return "最近睡眠偏浅，优先推荐助眠音律与冥想引导。";
        if (sleepType.contains("深睡")) return "最近深睡表现较好，推荐温和放松与维持节律类内容。";
        if (sleepType.contains("梦境")) return "近期快速眼动较活跃，推荐舒缓压力与睡前放松内容。";
        return "基于最近睡眠记录生成睡眠优化建议。";
    }
}
