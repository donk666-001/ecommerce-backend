package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.PsychologicalScaleMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleOptionMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleQuestionMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleTestAnswerMapper;
import cn.ppsnav.content.mapper.PsychologicalScaleTestRecordMapper;
import cn.ppsnav.content.model.dto.PsychologicalScaleTestSubmitDTO;
import cn.ppsnav.content.model.entity.PsychologicalScale;
import cn.ppsnav.content.model.entity.PsychologicalScaleOption;
import cn.ppsnav.content.model.entity.PsychologicalScaleQuestion;
import cn.ppsnav.content.model.entity.PsychologicalScaleTestAnswer;
import cn.ppsnav.content.model.entity.PsychologicalScaleTestRecord;
import cn.ppsnav.content.model.enums.PsychologicalScaleCode;
import cn.ppsnav.content.model.vo.PsychologicalScaleLatestVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleQuestionVO;
import cn.ppsnav.content.model.vo.PsychologicalScaleTestResultVO;
import cn.ppsnav.content.service.PsychologicalScaleService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PsychologicalScaleServiceImpl implements PsychologicalScaleService {

    private final PsychologicalScaleMapper scaleMapper;
    private final PsychologicalScaleQuestionMapper questionMapper;
    private final PsychologicalScaleOptionMapper optionMapper;
    private final PsychologicalScaleTestRecordMapper recordMapper;
    private final PsychologicalScaleTestAnswerMapper answerMapper;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final Map<String, String> SCALE_NAMES = Map.of(
            "SAS", "焦虑自评量表",
            "SDS", "抑郁自评量表",
            "PSS", "压力知觉量表",
            "CONSTITUTION", "体质测试"
    );

    private static final Map<String, String> CONSTITUTION_NAMES = Map.of(
            "qi_xu", "气虚质",
            "yang_xu", "阳虚质",
            "yin_xu", "阴虚质",
            "tan_shi", "痰湿质",
            "shi_re", "湿热质",
            "xue_yu", "血瘀质",
            "qi_yu", "气郁质",
            "te_bing", "特禀质",
            "ping_he", "平和质"
    );

    @Override
    public List<PsychologicalScaleQuestionVO> listQuestions(String scaleCode) {
        PsychologicalScale scale = getActiveScale(scaleCode);
        List<PsychologicalScaleQuestion> questions = questionMapper.selectList(new LambdaQueryWrapper<PsychologicalScaleQuestion>()
                .eq(PsychologicalScaleQuestion::getScaleId, scale.getId())
                .eq(PsychologicalScaleQuestion::getStatus, 1)
                .orderByAsc(PsychologicalScaleQuestion::getSortOrder));

        List<Long> questionIds = questions.stream().map(PsychologicalScaleQuestion::getId).toList();
        List<PsychologicalScaleOption> options = questionIds.isEmpty() ? List.of() : optionMapper.selectList(new LambdaQueryWrapper<PsychologicalScaleOption>()
                .in(PsychologicalScaleOption::getQuestionId, questionIds)
                .orderByAsc(PsychologicalScaleOption::getSortOrder));

        Map<Long, List<PsychologicalScaleOption>> optionMap = options.stream().collect(Collectors.groupingBy(PsychologicalScaleOption::getQuestionId));

        return questions.stream().map(q -> PsychologicalScaleQuestionVO.builder()
                .questionNo(q.getQuestionNo())
                .questionText(q.getQuestionText())
                .reverseScore(q.getReverseScore())
                .sortOrder(q.getSortOrder())
                .options(optionMap.getOrDefault(q.getId(), List.of()).stream()
                        .map(o -> PsychologicalScaleQuestionVO.OptionVO.builder()
                                .optionCode(o.getOptionCode())
                                .optionText(o.getOptionText())
                                .build())
                        .toList())
                .build()).toList();
    }

    @Override
    @Transactional
    public PsychologicalScaleTestResultVO submitTest(String scaleCode, PsychologicalScaleTestSubmitDTO dto) {
        PsychologicalScale scale = getActiveScale(scaleCode);
        if (dto.getUserId() == null || dto.getAnswers() == null || dto.getAnswers().isEmpty()) {
            throw new IllegalArgumentException("userId/answers 不能为空");
        }

        List<PsychologicalScaleQuestion> questions = questionMapper.selectList(new LambdaQueryWrapper<PsychologicalScaleQuestion>()
                .eq(PsychologicalScaleQuestion::getScaleId, scale.getId())
                .eq(PsychologicalScaleQuestion::getStatus, 1));
        Map<String, PsychologicalScaleQuestion> questionMap = questions.stream().collect(Collectors.toMap(PsychologicalScaleQuestion::getQuestionNo, q -> q));

        List<Long> questionIds = questions.stream().map(PsychologicalScaleQuestion::getId).toList();
        List<PsychologicalScaleOption> options = questionIds.isEmpty() ? List.of() : optionMapper.selectList(new LambdaQueryWrapper<PsychologicalScaleOption>()
                .in(PsychologicalScaleOption::getQuestionId, questionIds));

        Map<String, PsychologicalScaleOption> optionMap = new HashMap<>();
        Map<Long, PsychologicalScaleQuestion> idMap = questions.stream().collect(Collectors.toMap(PsychologicalScaleQuestion::getId, q -> q));
        for (PsychologicalScaleOption o : options) {
            PsychologicalScaleQuestion q = idMap.get(o.getQuestionId());
            if (q != null) {
                optionMap.put(q.getQuestionNo() + "_" + o.getOptionCode(), o);
            }
        }

        Map<String, Double> dimensionScores = new HashMap<>();
        List<PsychologicalScaleTestResultVO.AnswerVO> answerVOs = new ArrayList<>();
        List<PsychologicalScaleTestAnswer> answerEntities = new ArrayList<>();

        double rawScore = 0D;
        Map<String, Double> constitutionScores = new HashMap<>();
        for (PsychologicalScaleTestSubmitDTO.AnswerDTO answer : dto.getAnswers()) {
            PsychologicalScaleQuestion question = questionMap.get(answer.getQuestionNo());
            if (question == null) {
                throw new IllegalArgumentException("无效题号：" + answer.getQuestionNo());
            }
            PsychologicalScaleOption opt = optionMap.get(answer.getQuestionNo() + "_" + answer.getOptionCode());
            if (opt == null) {
                throw new IllegalArgumentException("无效选项：" + answer.getQuestionNo() + " / " + answer.getOptionCode());
            }

            int scored = opt.getScoreValue();
            if (question.getReverseScore() != null && question.getReverseScore() == 1) {
                scored = reverseScoreForScale(scaleCode, scored, opt.getScoreValue());
            }
            rawScore += scored;

            if ("CONSTITUTION".equalsIgnoreCase(scaleCode)) {
                String constitutionCode = inferConstitutionCode(question.getQuestionNo());
                if (constitutionCode != null) {
                    constitutionScores.merge(constitutionCode, (double) scored, Double::sum);
                }
            } else {
                dimensionScores.merge(question.getQuestionNo(), (double) scored, Double::sum);
            }

            answerVOs.add(PsychologicalScaleTestResultVO.AnswerVO.builder()
                    .questionNo(question.getQuestionNo())
                    .questionText(question.getQuestionText())
                    .optionCode(opt.getOptionCode())
                    .optionText(opt.getOptionText())
                    .scoreValue(scored)
                    .reverseScored(question.getReverseScore())
                    .build());

            PsychologicalScaleTestAnswer entity = new PsychologicalScaleTestAnswer();
            entity.setQuestionId(question.getId());
            entity.setQuestionNo(question.getQuestionNo());
            entity.setQuestionText(question.getQuestionText());
            entity.setOptionCode(opt.getOptionCode());
            entity.setOptionText(opt.getOptionText());
            entity.setScoreValue(scored);
            entity.setReverseScored(question.getReverseScore());
            answerEntities.add(entity);
        }

        double standardScore;
        String resultLevel;
        String resultDesc;
        String resultJson;
        Map<String, Double> finalDimensionScores = dimensionScores;
        if ("CONSTITUTION".equalsIgnoreCase(scaleCode)) {
            finalDimensionScores = normalizeConstitutionScores(constitutionScores);
            Map.Entry<String, Double> primary = findTopScore(finalDimensionScores);
            Map.Entry<String, Double> secondary = findSecondScore(finalDimensionScores, primary == null ? null : primary.getKey());
            standardScore = primary == null ? 0D : round2(primary.getValue());
            resultLevel = primary == null ? "未识别" : (primary.getValue() >= 60 ? "倾向明显" : "轻度倾向");
            resultDesc = buildConstitutionResultDesc(primary, secondary, finalDimensionScores);
            resultJson = buildConstitutionResultJson(finalDimensionScores, primary, secondary, resultDesc);
        } else {
            standardScore = calculateStandardScore(scaleCode, rawScore, scale.getTotalScoreMin(), scale.getTotalScoreMax());
            resultLevel = calculateResultLevel(scaleCode, standardScore);
            resultDesc = buildResultDesc(scaleCode, standardScore, resultLevel);
            resultJson = buildResultJson(scaleCode, finalDimensionScores, standardScore, rawScore, resultLevel, resultDesc);
        }

        PsychologicalScaleTestRecord record = new PsychologicalScaleTestRecord();
        record.setUserId(dto.getUserId());
        record.setScaleCode(scaleCode);
        record.setTestDate(LocalDate.now());
        record.setRawScore(rawScore);
        record.setStandardScore(standardScore);
        record.setResultLevel(resultLevel);
        record.setResultDesc(resultDesc);
        record.setResultJson(resultJson);
        recordMapper.insert(record);

        for (PsychologicalScaleTestAnswer a : answerEntities) {
            a.setTestRecordId(record.getId());
            answerMapper.insert(a);
        }

        return PsychologicalScaleTestResultVO.builder()
                .userId(dto.getUserId())
                .scaleCode(scaleCode)
                .scaleName(scale.getScaleName())
                .rawScore(rawScore)
                .standardScore(standardScore)
                .resultLevel(resultLevel)
                .resultDesc(resultDesc)
                .resultJson(resultJson)
                .dimensionScores(finalDimensionScores)
                .answers(answerVOs)
                .build();
    }

    @Override
    public PsychologicalScaleLatestVO getLatest(String scaleCode, Long userId) {
        getActiveScale(scaleCode);
        PsychologicalScaleTestRecord record = recordMapper.selectOne(new LambdaQueryWrapper<PsychologicalScaleTestRecord>()
                .eq(PsychologicalScaleTestRecord::getUserId, userId)
                .eq(PsychologicalScaleTestRecord::getScaleCode, scaleCode)
                .orderByDesc(PsychologicalScaleTestRecord::getTestDate)
                .last("LIMIT 1"));
        if (record == null) {
            return null;
        }
        return PsychologicalScaleLatestVO.builder()
                .testDate(record.getTestDate())
                .scaleCode(record.getScaleCode())
                .scaleName(SCALE_NAMES.getOrDefault(record.getScaleCode(), record.getScaleCode()))
                .rawScore(record.getRawScore())
                .standardScore(record.getStandardScore())
                .resultLevel(record.getResultLevel())
                .resultDesc(record.getResultDesc())
                .resultJson(record.getResultJson())
                .dimensionScores(parseJsonMap(record.getResultJson()))
                .build();
    }

    @Override
    public PsychologicalScaleLatestVO getLatestByUserId(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        PsychologicalScaleTestRecord record = recordMapper.selectOne(new LambdaQueryWrapper<PsychologicalScaleTestRecord>()
                .eq(PsychologicalScaleTestRecord::getUserId, userId)
                .orderByDesc(PsychologicalScaleTestRecord::getTestDate)
                .last("LIMIT 1"));
        if (record == null) {
            return null;
        }
        return PsychologicalScaleLatestVO.builder()
                .testDate(record.getTestDate())
                .scaleCode(record.getScaleCode())
                .scaleName(SCALE_NAMES.getOrDefault(record.getScaleCode(), record.getScaleCode()))
                .rawScore(record.getRawScore())
                .standardScore(record.getStandardScore())
                .resultLevel(record.getResultLevel())
                .resultDesc(record.getResultDesc())
                .resultJson(record.getResultJson())
                .dimensionScores(parseJsonMap(record.getResultJson()))
                .build();
    }

    @Override
    public List<PsychologicalScaleLatestVO> getHistory(String scaleCode, Long userId) {
        getActiveScale(scaleCode);
        return recordMapper.selectList(new LambdaQueryWrapper<PsychologicalScaleTestRecord>()
                        .eq(PsychologicalScaleTestRecord::getUserId, userId)
                        .eq(PsychologicalScaleTestRecord::getScaleCode, scaleCode)
                        .orderByDesc(PsychologicalScaleTestRecord::getTestDate))
                .stream()
                .map(r -> PsychologicalScaleLatestVO.builder()
                        .testDate(r.getTestDate())
                        .scaleCode(r.getScaleCode())
                        .scaleName(SCALE_NAMES.getOrDefault(r.getScaleCode(), r.getScaleCode()))
                        .rawScore(r.getRawScore())
                        .standardScore(r.getStandardScore())
                        .resultLevel(r.getResultLevel())
                        .resultDesc(r.getResultDesc())
                        .resultJson(r.getResultJson())
                        .dimensionScores(parseJsonMap(r.getResultJson()))
                        .build())
                .toList();
    }

    private PsychologicalScale getActiveScale(String scaleCode) {
        PsychologicalScaleCode.fromCode(scaleCode);
        PsychologicalScale scale = scaleMapper.selectOne(new LambdaQueryWrapper<PsychologicalScale>()
                .eq(PsychologicalScale::getScaleCode, scaleCode)
                .eq(PsychologicalScale::getStatus, 1));
        if (scale == null) {
            throw new IllegalArgumentException("量表不存在或已禁用：" + scaleCode);
        }
        return scale;
    }


    private int reverseScoreForScale(String scaleCode, int scoreValue, int original) {
        if ("PSS".equalsIgnoreCase(scaleCode)) {
            return 4 - original;
        }
        return scoreValue;
    }

    private double calculateStandardScore(String scaleCode, double rawScore, int min, int max) {
        if ("SAS".equalsIgnoreCase(scaleCode) || "SDS".equalsIgnoreCase(scaleCode)) {
            return round2(rawScore * 1.25);
        }
        if ("PSS".equalsIgnoreCase(scaleCode)) {
            return round2(rawScore);
        }
        return round2(rawScore);
    }

    private String calculateResultLevel(String scaleCode, double standardScore) {
        if ("SAS".equalsIgnoreCase(scaleCode) || "SDS".equalsIgnoreCase(scaleCode)) {
            if (standardScore < 50) return "正常";
            if (standardScore < 60) return "轻度";
            if (standardScore < 70) return "中度";
            return "重度";
        }
        if ("PSS".equalsIgnoreCase(scaleCode)) {
            if (standardScore < 20) return "低压力";
            if (standardScore < 30) return "中压力";
            return "高压力";
        }
        return "已完成";
    }

    private String buildResultDesc(String scaleCode, double standardScore, String level) {
        return switch (scaleCode.toUpperCase()) {
            case "SAS" -> "焦虑水平：" + level + "，标准分：" + standardScore;
            case "SDS" -> "抑郁水平：" + level + "，标准分：" + standardScore;
            case "PSS" -> "压力水平：" + level + "，总分：" + standardScore;
            case "CONSTITUTION" -> "体质测试已完成，详见 resultJson";
            default -> "测试已完成";
        };
    }

    private String buildConstitutionResultDesc(Map.Entry<String, Double> primary,
                                               Map.Entry<String, Double> secondary,
                                               Map<String, Double> dimensionScores) {
        String primaryName = primary == null ? "未识别" : CONSTITUTION_NAMES.getOrDefault(primary.getKey(), primary.getKey());
        String secondaryName = secondary == null ? "无" : CONSTITUTION_NAMES.getOrDefault(secondary.getKey(), secondary.getKey());
        Double primaryScore = primary == null ? null : round2(primary.getValue());
        Double secondaryScore = secondary == null ? null : round2(secondary.getValue());
        return "主体质：" + primaryName + (primaryScore == null ? "" : "（" + primaryScore + "分）")
                + "；兼体质：" + secondaryName + (secondaryScore == null ? "" : "（" + secondaryScore + "分）");
    }

    private String buildConstitutionResultJson(Map<String, Double> dimensionScores,
                                               Map.Entry<String, Double> primary,
                                               Map.Entry<String, Double> secondary,
                                               String resultDesc) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("scaleCode", "CONSTITUTION");
            payload.put("resultDesc", resultDesc);
            payload.put("dimensionScores", dimensionScores);
            if (primary != null) {
                payload.put("primaryConstitutionCode", primary.getKey());
                payload.put("primaryConstitutionName", CONSTITUTION_NAMES.getOrDefault(primary.getKey(), primary.getKey()));
                payload.put("primaryScore", round2(primary.getValue()));
            }
            if (secondary != null) {
                payload.put("secondaryConstitutionCode", secondary.getKey());
                payload.put("secondaryConstitutionName", CONSTITUTION_NAMES.getOrDefault(secondary.getKey(), secondary.getKey()));
                payload.put("secondaryScore", round2(secondary.getValue()));
            }
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("体质结果JSON生成失败", e);
        }
    }

    private Map<String, Double> normalizeConstitutionScores(Map<String, Double> scores) {
        Map<String, Double> result = new HashMap<>();
        for (String code : CONSTITUTION_NAMES.keySet()) {
            result.put(code, round2(scores.getOrDefault(code, 0D)));
        }
        return result;
    }

    private Map.Entry<String, Double> findTopScore(Map<String, Double> scores) {
        return scores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .orElse(null);
    }

    private Map.Entry<String, Double> findSecondScore(Map<String, Double> scores, String excludeKey) {
        return scores.entrySet().stream()
                .filter(e -> excludeKey == null || !excludeKey.equals(e.getKey()))
                .sorted(Map.Entry.<String, Double>comparingByValue().reversed())
                .findFirst()
                .orElse(null);
    }

    private String inferConstitutionCode(String questionNo) {
        if (questionNo == null || !questionNo.startsWith("Q") || questionNo.length() < 3) {
            return null;
        }
        int idx = Integer.parseInt(questionNo.substring(1));
        if (idx <= 3) return "qi_xu";
        if (idx <= 5) return "yang_xu";
        if (idx <= 7) return "yin_xu";
        if (idx <= 9) return "tan_shi";
        if (idx <= 11) return "shi_re";
        if (idx <= 13) return "xue_yu";
        if (idx <= 15) return "qi_yu";
        if (idx <= 17) return "te_bing";
        if (idx <= 19) return "ping_he";
        return "yin_xu";
    }

    private String buildResultJson(String scaleCode, Map<String, Double> dimensionScores, double standardScore, double rawScore, String level, String desc) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("scaleCode", scaleCode);
            payload.put("rawScore", rawScore);
            payload.put("standardScore", standardScore);
            payload.put("resultLevel", level);
            payload.put("resultDesc", desc);
            payload.put("dimensionScores", dimensionScores);
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("结果JSON生成失败", e);
        }
    }

    private Map<String, Double> parseJsonMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {})
                    .entrySet().stream()
                    .filter(e -> e.getValue() instanceof Number)
                    .collect(Collectors.toMap(Map.Entry::getKey, e -> ((Number) e.getValue()).doubleValue()));
        } catch (Exception e) {
            return Map.of();
        }
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
