package cn.ppsnav.content.service.impl;

import cn.ppsnav.api.content.dto.*;
import cn.ppsnav.content.mapper.*;
import cn.ppsnav.content.model.entity.*;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.SleepStageType;
import cn.ppsnav.content.service.InternalContentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * AI 管家内部查询服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InternalContentServiceImpl implements InternalContentService {

    private final SolarTermMapper solarTermMapper;
    private final SolarTermHealthContentMapper solarTermHealthContentMapper;
    private final DietTherapyRecipeMapper dietTherapyRecipeMapper;
    private final PsychologicalScaleTestRecordMapper psychologicalScaleTestRecordMapper;
    private final MenstrualRecordMapper menstrualRecordMapper;
    private final SleepRecordMapper sleepRecordMapper;

    // ──────────────────────── 用户画像 ────────────────────────

    @Override
    public UserProfileDTO getUserProfile(Long userId) {
        String constitution = getLatestConstitution(userId);
        String solarTerm = getCurrentSolarTermName();
        String menstrualPhase = getDominantMenstrualPhase(userId);
        String sleepType = getSleepType(userId);

        List<String> usedDimensions = new ArrayList<>();
        usedDimensions.add("节气");
        if (!"未测试体质".equals(constitution)) usedDimensions.add("体质测试");
        if (!"未记录经期".equals(menstrualPhase)) usedDimensions.add("经期记录");
        if (!"未记录睡眠".equals(sleepType)) usedDimensions.add("睡眠记录");

        UserProfileDTO dto = new UserProfileDTO();
        dto.setUserId(userId);
        dto.setConstitution(constitution);
        dto.setSolarTerm(solarTerm);
        dto.setMenstrualPhase(menstrualPhase);
        dto.setSleepType(sleepType);
        dto.setProfileTags(buildTags(constitution, solarTerm, menstrualPhase, sleepType));
        dto.setUsedDataDimensions(usedDimensions);
        return dto;
    }

    private String getLatestConstitution(Long userId) {
        PsychologicalScaleTestRecord record = psychologicalScaleTestRecordMapper.selectOne(
                new LambdaQueryWrapper<PsychologicalScaleTestRecord>()
                        .eq(PsychologicalScaleTestRecord::getUserId, userId)
                        .eq(PsychologicalScaleTestRecord::getScaleCode, "CONSTITUTION")
                        .orderByDesc(PsychologicalScaleTestRecord::getTestDate)
                        .last("LIMIT 1"));
        if (record == null || record.getResultJson() == null) return "未测试体质";
        String json = record.getResultJson();
        if (json.contains("primaryConstitutionName")) {
            int idx = json.indexOf("primaryConstitutionName");
            String sub = json.substring(idx);
            int colon = sub.indexOf(':');
            int q1 = sub.indexOf('"', colon + 1);
            int q2 = sub.indexOf('"', q1 + 1);
            if (q1 >= 0 && q2 > q1) return sub.substring(q1 + 1, q2);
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
        List<MenstrualRecord> records = menstrualRecordMapper.selectList(
                new LambdaQueryWrapper<MenstrualRecord>()
                        .eq(MenstrualRecord::getUserId, userId)
                        .orderByDesc(MenstrualRecord::getRecordDate)
                        .last("LIMIT 30"));
        if (records.isEmpty()) return "未记录经期";
        Map<Integer, Long> counts = records.stream()
                .collect(Collectors.groupingBy(MenstrualRecord::getCyclePhase, Collectors.counting()));
        Integer phase = counts.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse(null);
        return phase == null ? "未记录经期" : MenstrualCyclePhase.toText(phase);
    }

    private String getSleepType(Long userId) {
        List<SleepRecord> records = sleepRecordMapper.selectList(
                new LambdaQueryWrapper<SleepRecord>()
                        .eq(SleepRecord::getUserId, userId)
                        .orderByDesc(SleepRecord::getRecordDate)
                        .last("LIMIT 30"));
        if (records.isEmpty()) return "未记录睡眠";
        double avg = records.stream().mapToInt(SleepRecord::getSleepMinutes).average().orElse(0);
        long deepCnt = records.stream().filter(r -> SleepStageType.DEEP.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long remCnt = records.stream().filter(r -> SleepStageType.REM.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long coreCnt = records.stream().filter(r -> SleepStageType.CORE.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long awakeCnt = records.stream().filter(r -> SleepStageType.AWAKE.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        if (avg < 360 || awakeCnt > coreCnt) return "浅睡型";
        if (deepCnt >= remCnt && deepCnt >= coreCnt) return "深睡型";
        if (remCnt > deepCnt && remCnt > coreCnt) return "梦境活跃型";
        return "均衡型";
    }

    private List<String> buildTags(String constitution, String solarTerm, String menstrualPhase, String sleepType) {
        List<String> tags = new ArrayList<>(List.of(constitution, solarTerm, menstrualPhase, sleepType));
        if (constitution.contains("阴虚")) tags.add("滋阴");
        if (constitution.contains("阳虚")) tags.add("温补");
        if (sleepType.contains("浅睡")) tags.add("睡眠改善");
        if (menstrualPhase.contains("黄体")) tags.add("经期养护");
        return tags.stream().distinct().toList();
    }

    // ──────────────────────── 睡眠摘要 ────────────────────────

    @Override
    public SleepSummaryDTO getSleepSummary(Long userId, Integer days) {
        if (days == null || (days != 7 && days != 30)) {
            days = 7;
        }
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(days - 1L);

        List<SleepRecord> records = sleepRecordMapper.selectList(
                new LambdaQueryWrapper<SleepRecord>()
                        .eq(SleepRecord::getUserId, userId)
                        .ge(SleepRecord::getRecordDate, startDate)
                        .le(SleepRecord::getRecordDate, endDate)
                        .orderByAsc(SleepRecord::getRecordDate)
                        .orderByAsc(SleepRecord::getSleepTime));

        // 按日期聚合：取每日所有睡眠段之和作为当日总睡眠
        Map<LocalDate, List<SleepRecord>> byDay = records.stream()
                .collect(Collectors.groupingBy(SleepRecord::getRecordDate, LinkedHashMap::new, Collectors.toList()));

        int coveredDays = byDay.size();
        int totalMinutes = records.stream().mapToInt(SleepRecord::getSleepMinutes).sum();
        int averageSleepMinutes = coveredDays > 0 ? totalMinutes / coveredDays : 0;

        double avgQuality = records.stream().mapToInt(SleepRecord::getSleepQuality).average().orElse(0.0);

        long totalSegments = records.size();
        long deepSegments = records.stream().filter(r -> SleepStageType.DEEP.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long remSegments = records.stream().filter(r -> SleepStageType.REM.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long awakeSegments = records.stream().filter(r -> SleepStageType.AWAKE.getCode().equalsIgnoreCase(r.getSleepStage())).count();

        double deepRatio = totalSegments > 0 ? (double) deepSegments / totalSegments : 0.0;
        double remRatio = totalSegments > 0 ? (double) remSegments / totalSegments : 0.0;
        int awakeCount = (int) awakeSegments;

        String trend = calcTrend(byDay, days);

        // 每日明细
        List<SleepSummaryDailyDTO> dailyRecords = byDay.entrySet().stream().map(entry -> {
            SleepSummaryDailyDTO d = new SleepSummaryDailyDTO();
            d.setDate(entry.getKey());
            d.setSleepMinutes(entry.getValue().stream().mapToInt(SleepRecord::getSleepMinutes).sum());
            d.setAverageQuality(entry.getValue().stream().mapToInt(SleepRecord::getSleepQuality).average().orElse(0.0));
            return d;
        }).toList();

        SleepSummaryDTO dto = new SleepSummaryDTO();
        dto.setUserId(userId);
        dto.setDays(days);
        dto.setCoveredDays(coveredDays);
        dto.setAverageSleepMinutes(averageSleepMinutes);
        dto.setAverageQuality(Math.round(avgQuality * 10.0) / 10.0);
        dto.setDeepRatio(Math.round(deepRatio * 100.0) / 100.0);
        dto.setRemRatio(Math.round(remRatio * 100.0) / 100.0);
        dto.setAwakeCount(awakeCount);
        dto.setTrend(trend);
        dto.setDailyRecords(dailyRecords);
        return dto;
    }

    /**
     * 计算睡眠趋势：将时间窗口分前后两段，后段均值高于前段则 UP，低则 DOWN，否则 STABLE
     */
    private String calcTrend(Map<LocalDate, List<SleepRecord>> byDay, int days) {
        if (byDay.size() < 4) return "UNKNOWN";
        List<Map.Entry<LocalDate, List<SleepRecord>>> entries = new ArrayList<>(byDay.entrySet());
        int half = entries.size() / 2;
        double firstAvg = entries.subList(0, half).stream()
                .flatMap(e -> e.getValue().stream())
                .mapToInt(SleepRecord::getSleepMinutes).average().orElse(0);
        double secondAvg = entries.subList(half, entries.size()).stream()
                .flatMap(e -> e.getValue().stream())
                .mapToInt(SleepRecord::getSleepMinutes).average().orElse(0);
        if (secondAvg - firstAvg > 15) return "UP";
        if (firstAvg - secondAvg > 15) return "DOWN";
        return "STABLE";
    }

    // ──────────────────────── 知识检索 ────────────────────────

    @Override
    public List<WellnessKnowledgeDTO> searchWellnessKnowledge(WellnessKnowledgeQueryDTO request) {
        int limit = (request.getLimit() != null && request.getLimit() > 0)
                ? Math.min(request.getLimit(), 5) : 5;
        String query = request.getQuery() == null ? "" : request.getQuery().trim();
        List<String> tags = request.getTags() == null ? List.of() : request.getTags();

        List<WellnessKnowledgeDTO> results = new ArrayList<>();

        try {
            // 1. 检索节气养生内容
            LambdaQueryWrapper<SolarTermHealthContent> sthcQuery = new LambdaQueryWrapper<SolarTermHealthContent>()
                    .last("LIMIT " + limit);
            if (!query.isEmpty()) {
                sthcQuery.and(w -> w.like(SolarTermHealthContent::getContentTitle, query)
                        .or().like(SolarTermHealthContent::getContentText, query));
            }
            List<SolarTermHealthContent> sthcList = solarTermHealthContentMapper.selectList(sthcQuery);
            for (SolarTermHealthContent c : sthcList) {
                WellnessKnowledgeDTO dto = new WellnessKnowledgeDTO();
                dto.setSourceType("solar_term_health_content");
                dto.setSourceId(c.getId());
                dto.setTitle(c.getContentTitle());
                dto.setExcerpt(truncate(c.getContentText(), 200));
                dto.setTags(buildSthcTags(c));
                results.add(dto);
            }

            if (results.size() < limit) {
                // 2. 补充食疗方
                int remaining = limit - results.size();
                LambdaQueryWrapper<DietTherapyRecipe> dtrQuery = new LambdaQueryWrapper<DietTherapyRecipe>()
                        .last("LIMIT " + remaining);
                if (!query.isEmpty()) {
                    dtrQuery.and(w -> w.like(DietTherapyRecipe::getFoodName, query)
                            .or().like(DietTherapyRecipe::getEffectText, query));
                }
                List<DietTherapyRecipe> dtrList = dietTherapyRecipeMapper.selectList(dtrQuery);
                for (DietTherapyRecipe d : dtrList) {
                    WellnessKnowledgeDTO dto = new WellnessKnowledgeDTO();
                    dto.setSourceType("diet_therapy_recipe");
                    dto.setSourceId(d.getId());
                    dto.setTitle(d.getFoodName());
                    dto.setExcerpt(truncate(d.getEffectText(), 200));
                    dto.setTags(List.of("食疗"));
                    results.add(dto);
                }
            }
        } catch (Exception e) {
            log.warn("[内部内容检索] 检索异常，返回空列表: {}", e.getMessage());
            return Collections.emptyList();
        }

        return results;
    }

    private List<String> buildSthcTags(SolarTermHealthContent c) {
        List<String> tags = new ArrayList<>();
        // contentType：1=养生建议 2=食疗推荐 3=作息建议 4=情绪调理
        switch (c.getContentType()) {
            case 1 -> tags.add("养生");
            case 2 -> tags.add("食疗");
            case 3 -> tags.add("作息");
            case 4 -> tags.add("情绪");
        }
        return tags;
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return "";
        return text.length() > maxLen ? text.substring(0, maxLen) + "…" : text;
    }
}
