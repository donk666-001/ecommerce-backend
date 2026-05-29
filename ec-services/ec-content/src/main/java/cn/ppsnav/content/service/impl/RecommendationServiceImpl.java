package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.DietTherapyRecipeMapper;
import cn.ppsnav.content.mapper.MeditationContentMapper;
import cn.ppsnav.content.mapper.SleepRecordMapper;
import cn.ppsnav.content.mapper.SolarTermHealthContentMapper;
import cn.ppsnav.content.mapper.SolarTermMapper;
import cn.ppsnav.content.mapper.TcmCourseMapper;
import cn.ppsnav.content.mapper.WellnessMediaResourceMapper;
import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.MeditationContent;
import cn.ppsnav.content.model.entity.SleepRecord;
import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import cn.ppsnav.content.model.entity.TcmCourse;
import cn.ppsnav.content.model.entity.WellnessMediaResource;
import cn.ppsnav.content.model.enums.RecommendationCategory;
import cn.ppsnav.content.model.enums.SleepStageType;
import cn.ppsnav.content.model.enums.WellnessMediaType;
import cn.ppsnav.content.model.vo.RecommendationCardVO;
import cn.ppsnav.content.model.vo.RecommendationGroupVO;
import cn.ppsnav.content.model.vo.RecommendationHomeVO;
import cn.ppsnav.content.model.vo.UserProfileVO;
import cn.ppsnav.content.service.RecommendationService;
import cn.ppsnav.content.service.UserProfileService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationServiceImpl implements RecommendationService {

    private final DietTherapyRecipeMapper dietTherapyRecipeMapper;
    private final SolarTermHealthContentMapper solarTermHealthContentMapper;
    private final SolarTermMapper solarTermMapper;
    private final SleepRecordMapper sleepRecordMapper;
    private final MeditationContentMapper meditationContentMapper;
    private final TcmCourseMapper tcmCourseMapper;
    private final WellnessMediaResourceMapper wellnessMediaResourceMapper;
    private final UserProfileService userProfileService;

    @Override
    public RecommendationHomeVO getHomeRecommendations(Long userId) {
        UserProfileVO profile = userProfileService.getUserProfile(userId);
        List<RecommendationGroupVO> groups = List.of(
                groupOf(RecommendationCategory.DIET_THERAPY, limit(listDietTherapy(profile, userId), 3)),
                groupOf(RecommendationCategory.HEALTH_PLAN, limit(listHealthPlans(profile, userId), 3)),
                groupOf(RecommendationCategory.SLEEP_MUSIC, limit(listSleepMusic(profile, userId), 3)),
                groupOf(RecommendationCategory.MEDITATION, limit(listMeditation(profile, userId), 3)),
                groupOf(RecommendationCategory.TCM_COURSE, limit(listTcmCourses(profile, userId), 3))
        );
        return RecommendationHomeVO.builder()
                .userId(userId)
                .title("今日为你精选")
                .summary("根据你的体质、经期、睡眠和节气动态推荐")
                .groups(groups)
                .build();
    }

    @Override
    public List<RecommendationCardVO> listRecommendationsByCategory(String category, Long userId) {
        RecommendationCategory categoryEnum = RecommendationCategory.fromCode(category);
        UserProfileVO profile = userProfileService.getUserProfile(userId);
        return switch (categoryEnum) {
            case DIET_THERAPY -> listDietTherapy(profile, userId);
            case HEALTH_PLAN -> listHealthPlans(profile, userId);
            case SLEEP_MUSIC -> listSleepMusic(profile, userId);
            case MEDITATION -> listMeditation(profile, userId);
            case TCM_COURSE -> listTcmCourses(profile, userId);
        };
    }

    private List<RecommendationCardVO> listDietTherapy(UserProfileVO profile, Long userId) {
        List<DietTherapyRecipe> recipes = dietTherapyRecipeMapper.selectList(new LambdaQueryWrapper<DietTherapyRecipe>()
                .orderByDesc(DietTherapyRecipe::getCreatedAt)
                .last("LIMIT 20"));
        List<RecommendationCardVO> result = new ArrayList<>();
        for (DietTherapyRecipe recipe : recipes) {
            double score = 0.5;
            String constitution = profile.getSummary().getConstitution();
            String menstrualPhase = profile.getSummary().getMenstrualPhase();
            if (constitution != null && constitution.contains("阴虚")) score += 0.25;
            if (constitution != null && constitution.contains("阳虚")) score += 0.2;
            if (menstrualPhase != null && menstrualPhase.contains("黄体")) score += 0.2;
            score += normalizeRecipeScore(recipe.getPropertyLevel());
            result.add(RecommendationCardVO.builder()
                    .id(recipe.getId())
                    .category(RecommendationCategory.DIET_THERAPY.getCode())
                    .categoryText(RecommendationCategory.DIET_THERAPY.getDesc())
                    .title(recipe.getFoodName())
                    .subtitle(recipe.getUsageNote())
                    .coverUrl(null)
                    .reason(recipe.getEffectText())
                    .targetType("diet-therapy")
                    .targetId(recipe.getId())
                    .targetUrl("/diet-therapy/" + recipe.getId())
                    .tags(List.of("食疗", profile.getSummary().getConstitution(), profile.getSummary().getMenstrualPhase()))
                    .score(score)
                    .build());
        }
        result.sort(Comparator.comparing(RecommendationCardVO::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private List<RecommendationCardVO> listHealthPlans(UserProfileVO profile, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        SolarTerm term = solarTermMapper.selectOne(new LambdaQueryWrapper<SolarTerm>()
                .eq(SolarTerm::getStatus, 1)
                .le(SolarTerm::getStartTime, now)
                .ge(SolarTerm::getEndTime, now)
                .orderByDesc(SolarTerm::getStartTime)
                .last("LIMIT 1"));
        List<SolarTermHealthContent> contents = term == null ? List.of() : solarTermHealthContentMapper.selectList(new LambdaQueryWrapper<SolarTermHealthContent>()
                .eq(SolarTermHealthContent::getSolarTermId, term.getId())
                .isNull(SolarTermHealthContent::getDeletedAt)
                .orderByAsc(SolarTermHealthContent::getSortOrder));
        List<RecommendationCardVO> result = new ArrayList<>();
        for (SolarTermHealthContent content : contents) {
            double score = 0.55;
            if (profile.getSummary().getSolarTerm() != null && profile.getSummary().getSolarTerm().equals(term == null ? null : term.getTermName())) {
                score += 0.3;
            }
            if (profile.getSummary().getMenstrualPhase() != null && profile.getSummary().getMenstrualPhase().contains("月经")) score += 0.1;
            result.add(RecommendationCardVO.builder()
                    .id(content.getId())
                    .category(RecommendationCategory.HEALTH_PLAN.getCode())
                    .categoryText(RecommendationCategory.HEALTH_PLAN.getDesc())
                    .title(content.getContentTitle())
                    .subtitle(content.getContentText() == null ? null : content.getContentText().substring(0, Math.min(40, content.getContentText().length())))
                    .coverUrl(null)
                    .reason(term == null ? "节气养生" : term.getTermName() + " 养生内容")
                    .targetType("solar-term-health")
                    .targetId(content.getId())
                    .targetUrl("/solar-term-health/" + content.getId())
                    .tags(List.of("养生", term == null ? "节气" : term.getTermName()))
                    .score(score)
                    .build());
        }
        result.sort(Comparator.comparing(RecommendationCardVO::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private List<RecommendationCardVO> listSleepMusic(UserProfileVO profile, Long userId) {
        List<WellnessMediaResource> media = wellnessMediaResourceMapper.selectList(new LambdaQueryWrapper<WellnessMediaResource>()
                .eq(WellnessMediaResource::getStatus, 1)
                .eq(WellnessMediaResource::getMediaType, WellnessMediaType.SLEEP_MUSIC.getCode())
                .orderByDesc(WellnessMediaResource::getCreatedAt)
                .last("LIMIT 20"));
        List<SleepRecord> sleepRecords = sleepRecordMapper.selectList(new LambdaQueryWrapper<SleepRecord>()
                .eq(SleepRecord::getUserId, userId)
                .orderByDesc(SleepRecord::getRecordDate)
                .orderByDesc(SleepRecord::getSleepTime)
                .last("LIMIT 30"));
        double avgSleep = sleepRecords.isEmpty() ? 0 : sleepRecords.stream().mapToInt(SleepRecord::getSleepMinutes).average().orElse(0);
        long awakeCount = sleepRecords.stream().filter(r -> SleepStageType.AWAKE.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        long deepCount = sleepRecords.stream().filter(r -> SleepStageType.DEEP.getCode().equalsIgnoreCase(r.getSleepStage())).count();
        String sleepType = profile.getSummary().getSleepType();
        List<RecommendationCardVO> result = new ArrayList<>();

        for (WellnessMediaResource m : media) {
            double score = avgSleep < 360 ? 0.9 : 0.72;
            if (awakeCount > deepCount) score += 0.08;
            if (sleepType != null && sleepType.contains("浅睡")) score += 0.08;
            result.add(RecommendationCardVO.builder()
                    .id(m.getId())
                    .category(RecommendationCategory.SLEEP_MUSIC.getCode())
                    .categoryText(RecommendationCategory.SLEEP_MUSIC.getDesc())
                    .title(m.getMediaName())
                    .subtitle(m.getDescription())
                    .coverUrl(null)
                    .reason(buildSleepMusicReason(profile, m))
                    .targetType("wellness-media")
                    .targetId(m.getId())
                    .targetUrl(m.getMediaUrl())
                    .tags(List.of("助眠", m.getMediaCategory(), sleepType == null ? "" : sleepType))
                    .score(score)
                    .build());
        }

        result.sort(Comparator.comparing(RecommendationCardVO::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private List<RecommendationCardVO> listMeditation(UserProfileVO profile, Long userId) {
        boolean emotionHigh = profile.getSummary().getConstitution() != null && profile.getSummary().getConstitution().contains("未测试体质");
        List<MeditationContent> contents = meditationContentMapper.selectList(new LambdaQueryWrapper<MeditationContent>()
                .eq(MeditationContent::getStatus, 1)
                .orderByDesc(MeditationContent::getCreatedAt)
                .last("LIMIT 20"));
        List<RecommendationCardVO> result = new ArrayList<>();
        for (MeditationContent content : contents) {
            double score = 0.55;
            String sleepType = profile.getSummary().getSleepType();
            if (sleepType != null && sleepType.contains("浅睡")) score += 0.2;
            if (sleepType != null && sleepType.contains("梦境")) score += 0.1;
            if (emotionHigh) score += 0.15;
            result.add(RecommendationCardVO.builder()
                    .id(content.getId())
                    .category(RecommendationCategory.MEDITATION.getCode())
                    .categoryText(RecommendationCategory.MEDITATION.getDesc())
                    .title(content.getContentTitle())
                    .subtitle(content.getContentSubtitle())
                    .coverUrl(content.getContentCover())
                    .reason(buildMeditationReason(profile, content))
                    .targetType("meditation-content")
                    .targetId(content.getId())
                    .targetUrl(content.getAudioUrl() != null ? content.getAudioUrl() : content.getVideoUrl())
                    .tags(List.of("冥想", content.getContentCategory(), sleepType))
                    .score(score)
                    .build());
        }
        result.sort(Comparator.comparing(RecommendationCardVO::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private List<RecommendationCardVO> listTcmCourses(UserProfileVO profile, Long userId) {
        List<TcmCourse> courses = tcmCourseMapper.selectList(new LambdaQueryWrapper<TcmCourse>()
                .eq(TcmCourse::getStatus, 1)
                .orderByDesc(TcmCourse::getCreatedAt)
                .last("LIMIT 20"));
        List<RecommendationCardVO> result = new ArrayList<>();
        for (TcmCourse course : courses) {
            double score = 0.5;
            String constitution = profile.getSummary().getConstitution();
            String menstrualPhase = profile.getSummary().getMenstrualPhase();
            String solarTerm = profile.getSummary().getSolarTerm();
            if (constitution != null && !constitution.contains("未测试")) score += 0.15;
            if (menstrualPhase != null && menstrualPhase.contains("月经")) score += 0.1;
            if (solarTerm != null && !solarTerm.contains("当前节气")) score += 0.1;
            result.add(RecommendationCardVO.builder()
                    .id(course.getId())
                    .category(RecommendationCategory.TCM_COURSE.getCode())
                    .categoryText(RecommendationCategory.TCM_COURSE.getDesc())
                    .title(course.getCourseTitle())
                    .subtitle(course.getCourseSubtitle())
                    .coverUrl(course.getCoverUrl())
                    .reason(buildCourseReason(profile, course))
                    .targetType("tcm-course")
                    .targetId(course.getId())
                    .targetUrl(course.getContentUrl())
                    .tags(List.of("中医课程", course.getCourseCategory(), course.getCourseLevel()))
                    .score(score)
                    .build());
        }
        result.sort(Comparator.comparing(RecommendationCardVO::getScore, Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }

    private String buildSleepMusicReason(UserProfileVO profile, WellnessMediaResource media) {
        String sleepType = profile.getSummary().getSleepType();
        String category = media.getMediaCategory();
        if (sleepType != null && sleepType.contains("浅睡")) return "最近睡眠偏浅，优先推荐更安静、更稳定的助眠音律。";
        if (sleepType != null && sleepType.contains("梦境")) return "近期梦境较活跃，推荐节奏平稳、减少刺激的音律。";
        if ("助眠".equalsIgnoreCase(category)) return "当前内容专为睡前放松与入睡准备设计。";
        return "根据你的睡眠记录推荐合适的助眠音律。";
    }

    private String buildMeditationReason(UserProfileVO profile, MeditationContent content) {
        String sleepType = profile.getSummary().getSleepType();
        String category = content.getContentCategory();
        if (sleepType != null && sleepType.contains("浅睡")) return "最近睡眠偏浅，优先推荐睡前放松和正念冥想引导。";
        if ("stress_relief".equalsIgnoreCase(category)) return "当前内容适合情绪波动、压力偏高时进行放松练习。";
        if ("breathing".equalsIgnoreCase(category)) return "当前内容适合睡前稳定呼吸、帮助身心放松。";
        return "结合情绪与睡眠状态，优先推荐情绪舒缓型冥想内容。";
    }

    private String buildCourseReason(UserProfileVO profile, TcmCourse course) {
        String constitution = profile.getSummary().getConstitution();
        String menstrualPhase = profile.getSummary().getMenstrualPhase();
        String category = course.getCourseCategory();
        if (constitution != null && constitution.contains("阴虚")) return "体质偏阴虚，推荐滋阴与作息调理课程。";
        if (menstrualPhase != null && menstrualPhase.contains("黄体")) return "当前处于黄体期，推荐缓解不适和体质调理课程。";
        if ("sleep".equalsIgnoreCase(category)) return "课程聚焦睡眠调理，适合入睡困难或睡眠浅的人群。";
        if ("constitution".equalsIgnoreCase(category)) return "课程聚焦体质调理，适合想建立长期养护习惯的用户。";
        return "根据你的体质、经期和节气情况推荐中医课程。";
    }

    private RecommendationGroupVO groupOf(RecommendationCategory category, List<RecommendationCardVO> cards) {
        return RecommendationGroupVO.builder()
                .category(category.getCode())
                .categoryText(category.getDesc())
                .cards(cards)
                .build();
    }

    private List<RecommendationCardVO> limit(List<RecommendationCardVO> cards, int max) {
        if (cards == null || cards.size() <= max) {
            return cards;
        }
        return cards.subList(0, max);
    }

    private double normalizeRecipeScore(Integer propertyLevel) {
        if (propertyLevel == null) return 0;
        return Math.min(Math.max(propertyLevel / 10.0, 0), 0.15);
    }
}
