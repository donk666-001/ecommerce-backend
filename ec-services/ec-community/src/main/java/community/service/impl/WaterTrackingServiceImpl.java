package community.service.impl;

import cn.ppsnav.api.content.client.ContentSeasonalHealthFeignClient;
import cn.ppsnav.api.content.dto.CurrentSolarTermDTO;
import cn.ppsnav.api.content.dto.SleepRecordDTO;
import cn.ppsnav.common.core.result.Result;
import community.mapper.WaterDailyProgressMapper;
import community.mapper.WaterDailyTargetMapper;
import community.model.dto.WaterTodayCupsUpdateDTO;
import community.model.dto.WaterTodayTargetUpdateDTO;
import community.model.entity.WaterDailyProgress;
import community.model.entity.WaterDailyTarget;
import community.model.vo.WaterTodayOverviewVO;
import community.service.WaterTrackingService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class WaterTrackingServiceImpl implements WaterTrackingService {

    private final ContentSeasonalHealthFeignClient contentSeasonalHealthFeignClient;
    private final WaterDailyTargetMapper waterDailyTargetMapper;
    private final WaterDailyProgressMapper waterDailyProgressMapper;

    @Override
    public WaterTodayOverviewVO getTodayOverview(Long userId) {
        if (userId == null) throw new IllegalArgumentException("userId 不能为空");
        LocalDate today = LocalDate.now();
        WaterDailyTarget target = getOrCreateTarget(userId, today);
        WaterDailyProgress progress = getOrCreateProgress(userId, today);
        return buildOverview(userId, today, target, progress);
    }

    @Override
    @Transactional
    public WaterTodayOverviewVO updateTodayTarget(WaterTodayTargetUpdateDTO dto) {
        if (dto == null || dto.getUserId() == null) throw new IllegalArgumentException("userId 不能为空");
        LocalDate date = dto.getStatDate() == null ? LocalDate.now() : dto.getStatDate();
        int targetMl = dto.getTargetMl() == null ? 2000 : dto.getTargetMl();
        int cupMl = dto.getCupMl() == null ? 250 : dto.getCupMl();
        if (targetMl <= 0 || cupMl <= 0) throw new IllegalArgumentException("targetMl/cupMl 必须大于0");

        WaterDailyTarget target = getOrCreateTarget(dto.getUserId(), date);
        target.setTargetMl(targetMl);
        target.setCupMl(cupMl);
        target.setTargetCups((int) Math.ceil(targetMl * 1.0 / cupMl));
        waterDailyTargetMapper.updateById(target);

        WaterDailyProgress progress = getOrCreateProgress(dto.getUserId(), date);
        return buildOverview(dto.getUserId(), date, target, progress);
    }

    @Override
    @Transactional
    public WaterTodayOverviewVO updateTodayCups(WaterTodayCupsUpdateDTO dto) {
        if (dto == null || dto.getUserId() == null) throw new IllegalArgumentException("userId 不能为空");
        LocalDate date = dto.getStatDate() == null ? LocalDate.now() : dto.getStatDate();
        int currentCups = dto.getCurrentCups() == null ? 0 : dto.getCurrentCups();
        if (currentCups < 0) throw new IllegalArgumentException("currentCups 不能小于0");

        WaterDailyTarget target = getOrCreateTarget(dto.getUserId(), date);
        WaterDailyProgress progress = getOrCreateProgress(dto.getUserId(), date);
        progress.setCurrentCups(currentCups);
        progress.setCurrentMl(currentCups * target.getCupMl());
        waterDailyProgressMapper.updateById(progress);
        return buildOverview(dto.getUserId(), date, target, progress);
    }

    private WaterTodayOverviewVO buildOverview(Long userId, LocalDate date, WaterDailyTarget target, WaterDailyProgress progress) {
        int remainingMl = Math.max(target.getTargetMl() - progress.getCurrentMl(), 0);
        int progressPercent = target.getTargetMl() <= 0 ? 0 : Math.min((int) Math.floor(progress.getCurrentMl() * 100.0 / target.getTargetMl()), 100);
        String sleepHint = buildSleepHint(userId, date);
        String solarHint = buildSolarTermHint();
        String tipText = buildCardTipText(remainingMl, solarHint, sleepHint);
        return WaterTodayOverviewVO.builder()
                .userId(userId)
                .statDate(date)
                .targetMl(target.getTargetMl())
                .cupMl(target.getCupMl())
                .currentMl(progress.getCurrentMl())
                .targetCups(target.getTargetCups())
                .currentCups(progress.getCurrentCups())
                .remainingMl(remainingMl)
                .progressPercent(progressPercent)
                .tipText(tipText)
                .build();
    }

    private String buildSolarTermHint() {
        try {
            Result<CurrentSolarTermDTO> result = contentSeasonalHealthFeignClient.getCurrentSolarTermData();
            CurrentSolarTermDTO dto = result == null ? null : result.getData();
            String termName = dto == null || dto.getSolarTerm() == null ? null : dto.getSolarTerm().getTermName();
            if (termName == null || termName.isBlank()) {
                return "建议温水少量多次补水";
            }
            return switch (termName) {
                case "立夏", "小满", "夏至", "小暑", "大暑" -> "小满时节宜温水代茶";
                case "立秋", "处暑", "白露", "秋分", "寒露", "霜降" -> "秋燥时节宜润养补水";
                case "立冬", "小雪", "大雪", "冬至", "小寒", "大寒" -> "寒凉时节宜温热饮水";
                default -> "建议温水少量多次补水";
            };
        } catch (Exception e) {
            return "建议温水少量多次补水";
        }
    }

    private String buildSleepHint(Long userId, LocalDate date) {
        try {
            LocalDate yesterday = date.minusDays(1);
            Result<java.util.List<SleepRecordDTO>> sleepResult = contentSeasonalHealthFeignClient.getSleepRecordsByDate(userId, yesterday);
            java.util.List<SleepRecordDTO> records = sleepResult == null ? java.util.List.of() : sleepResult.getData();
            if (records == null || records.isEmpty()) {
                return "昨晚睡眠暂无记录，今天记得温柔补水";
            }
            int totalMinutes = records.stream().mapToInt(r -> r.getSleepMinutes() == null ? 0 : r.getSleepMinutes()).sum();
            double avgQuality = records.stream()
                    .mapToInt(r -> r.getSleepQuality() == null ? 0 : r.getSleepQuality())
                    .average().orElse(0);
            if (totalMinutes < 360) {
                return "昨晚睡眠偏短，今天少量多次补水更合适";
            }
            if (avgQuality < 3) {
                return "昨晚睡眠一般，今天温和补水，慢慢来";
            }
            return "昨晚睡得不错，继续保持稳定补水";
        } catch (Exception e) {
            return "昨晚睡眠暂无记录，今天记得温柔补水";
        }
    }

    private String buildCardTipText(int remainingMl, String solarHint, String sleepHint) {
        if (remainingMl > 0) {
            return "还差 " + remainingMl + "ml，" + solarHint + "，" + sleepHint;
        }
        return "今日已达标，" + solarHint + "，" + sleepHint;
    }

    private WaterDailyTarget getOrCreateTarget(Long userId, LocalDate date) {
        WaterDailyTarget target = waterDailyTargetMapper.selectOne(new LambdaQueryWrapper<WaterDailyTarget>()
                .eq(WaterDailyTarget::getUserId, userId)
                .eq(WaterDailyTarget::getStatDate, date)
                .last("LIMIT 1"));
        if (target == null) {
            target = new WaterDailyTarget();
            target.setUserId(userId);
            target.setStatDate(date);
            target.setTargetMl(2000);
            target.setCupMl(250);
            target.setTargetCups(8);
            waterDailyTargetMapper.insert(target);
        }
        return target;
    }

    private WaterDailyProgress getOrCreateProgress(Long userId, LocalDate date) {
        WaterDailyProgress progress = waterDailyProgressMapper.selectOne(new LambdaQueryWrapper<WaterDailyProgress>()
                .eq(WaterDailyProgress::getUserId, userId)
                .eq(WaterDailyProgress::getStatDate, date)
                .last("LIMIT 1"));
        if (progress == null) {
            progress = new WaterDailyProgress();
            progress.setUserId(userId);
            progress.setStatDate(date);
            progress.setCurrentCups(0);
            progress.setCurrentMl(0);
            waterDailyProgressMapper.insert(progress);
        }
        return progress;
    }
}
