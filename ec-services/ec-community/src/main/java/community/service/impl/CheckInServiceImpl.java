package community.service.impl;

import cn.ppsnav.api.content.client.ContentSeasonalHealthFeignClient;
import cn.ppsnav.api.content.dto.CurrentSolarTermDTO;
import cn.ppsnav.common.core.result.Result;
import community.mapper.CheckInDailyContentMapper;
import community.mapper.CheckInMilestoneConfigMapper;
import community.mapper.CheckInMonthlyStatMapper;
import community.mapper.CheckInRecordItemMapper;
import community.mapper.CheckInRecordMapper;
import community.model.dto.CheckInMonthQueryDTO;
import community.model.dto.CheckInMoodSaveDTO;
import community.model.dto.CheckInWeekQueryDTO;
import community.model.entity.CheckInDailyContent;
import community.model.entity.CheckInMilestoneConfig;
import community.model.entity.CheckInMonthlyStat;
import community.model.entity.CheckInRecord;
import community.model.vo.CheckInMilestoneVO;
import community.model.vo.CheckInMonthVO;
import community.model.vo.CheckInMoodVO;
import community.model.vo.CheckInTodayOverviewVO;
import community.model.vo.CheckInWeekVO;
import community.model.vo.SolarTermVO;
import community.service.CheckInService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CheckInServiceImpl implements CheckInService {

    private final ContentSeasonalHealthFeignClient contentSeasonalHealthFeignClient;
    private final CheckInRecordMapper checkInRecordMapper;
    private final CheckInDailyContentMapper checkInDailyContentMapper;
    private final CheckInRecordItemMapper checkInRecordItemMapper;
    private final CheckInMonthlyStatMapper checkInMonthlyStatMapper;
    private final CheckInMilestoneConfigMapper checkInMilestoneConfigMapper;

    @Override
    public CheckInTodayOverviewVO getTodayOverview(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        LocalDate today = LocalDate.now();
        Result<CurrentSolarTermDTO> solarResult = contentSeasonalHealthFeignClient.getCurrentSolarTermData();
        CurrentSolarTermDTO currentSolarTerm = solarResult == null ? null : solarResult.getData();

        CheckInRecord record = checkInRecordMapper.selectOne(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, userId)
                .eq(CheckInRecord::getCheckinDate, today)
                .last("LIMIT 1"));

        List<CheckInDailyContent> contents = checkInDailyContentMapper.selectList(new LambdaQueryWrapper<CheckInDailyContent>()
                .eq(CheckInDailyContent::getUserId, userId)
                .isNull(CheckInDailyContent::getDeletedAt)
                .orderByAsc(CheckInDailyContent::getSortOrder)
                .orderByAsc(CheckInDailyContent::getId));

        int completedCount = record == null ? 0 : safeInt(record.getCompletedCount());
        int totalCount = record == null ? contents.size() : safeInt(record.getTotalCount());
        int totalScore = record == null ? 0 : safeInt(record.getTotalScore());
        boolean completed = record != null && Integer.valueOf(1).equals(record.getIsCompleted());
        int streakDays = countStreakDays(userId, today);

        return CheckInTodayOverviewVO.builder()
                .userId(userId)
                .date(today)
                .solarTerm(currentSolarTerm == null ? null : toSolarTermVO(currentSolarTerm.getSolarTerm()))
                .completed(completed)
                .mood(record == null ? 3 : safeInt(record.getMood()))
                .moodText(moodText(record == null ? 3 : safeInt(record.getMood())))
                .streakDays(streakDays)
                .totalScore(totalScore)
                .completedCount(completedCount)
                .totalCount(totalCount)
                .dailyContents(contents.stream().map(c -> CheckInTodayOverviewVO.DailyContentVO.builder()
                        .targetTitle(c.getTargetTitle())
                        .content(c.getContent())
                        .status(c.getStatus())
                        .build()).toList())
                .build();
    }

    @Override
    @Transactional
    public CheckInMoodVO saveTodayMood(CheckInMoodSaveDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate checkinDate = dto.getCheckinDate() == null ? LocalDate.now() : dto.getCheckinDate();
        Integer mood = dto.getMood() == null ? 3 : dto.getMood();
        validateMood(mood);

        CheckInRecord record = checkInRecordMapper.selectOne(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, dto.getUserId())
                .eq(CheckInRecord::getCheckinDate, checkinDate)
                .last("LIMIT 1"));

        if (record == null) {
            record = new CheckInRecord();
            record.setUserId(dto.getUserId());
            record.setCheckinDate(checkinDate);
            record.setMood(mood);
            checkInRecordMapper.insert(record);
        } else {
            record.setMood(mood);
            checkInRecordMapper.updateById(record);
        }

        return CheckInMoodVO.builder()
                .userId(dto.getUserId())
                .checkinDate(checkinDate)
                .mood(mood)
                .moodText(moodText(mood))
                .build();
    }

    @Override
    @Transactional
    public CheckInWeekVO getWeekOverview(CheckInWeekQueryDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate anchor = dto.getDate() == null ? LocalDate.now() : dto.getDate();
        LocalDate weekStart = anchor.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = weekStart.plusDays(6);

        List<CheckInRecord> records = checkInRecordMapper.selectList(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, dto.getUserId())
                .between(CheckInRecord::getCheckinDate, weekStart, weekEnd)
                .orderByAsc(CheckInRecord::getCheckinDate));

        List<CheckInWeekVO.DayVO> days = new ArrayList<>();
        int completedDays = 0;
        int totalScore = 0;
        for (LocalDate d = weekStart; !d.isAfter(weekEnd); d = d.plusDays(1)) {
            LocalDate currentDate = d;
            CheckInRecord record = records.stream()
                    .filter(r -> currentDate.equals(r.getCheckinDate()))
                    .findFirst()
                    .orElse(null);
            boolean hasRecord = record != null;
            boolean completed = hasRecord && Integer.valueOf(1).equals(record.getIsCompleted());
            int dayScore = hasRecord ? safeInt(record.getTotalScore()) : 0;
            int mood = hasRecord ? safeInt(record.getMood()) : 3;
            if (completed) completedDays++;
            totalScore += dayScore;
            days.add(CheckInWeekVO.DayVO.builder()
                    .date(currentDate)
                    .hasRecord(hasRecord)
                    .completed(completed)
                    .completedText(completed ? "已完成" : "未完成")
                    .totalScore(dayScore)
                    .mood(mood)
                    .moodText(moodText(mood))
                    .build());
        }

        days.sort(Comparator.comparing(CheckInWeekVO.DayVO::getDate));

        return CheckInWeekVO.builder()
                .userId(dto.getUserId())
                .weekStart(weekStart)
                .weekEnd(weekEnd)
                .completedDays(completedDays)
                .totalScore(totalScore)
                .days(days)
                .build();
    }

    @Override
    @Transactional
    public CheckInMonthVO getMonthOverview(CheckInMonthQueryDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate anchor = dto.getMonth() == null ? LocalDate.now() : dto.getMonth();
        YearMonth yearMonth = YearMonth.of(anchor.getYear(), anchor.getMonthValue());
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();

        List<CheckInRecord> records = checkInRecordMapper.selectList(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, dto.getUserId())
                .between(CheckInRecord::getCheckinDate, monthStart, monthEnd)
                .orderByAsc(CheckInRecord::getCheckinDate));

        List<CheckInMonthVO.DayVO> days = new ArrayList<>();
        int completedDays = 0;
        int totalScore = 0;
        for (LocalDate d = monthStart; !d.isAfter(monthEnd); d = d.plusDays(1)) {
            LocalDate currentDate = d;
            CheckInRecord record = records.stream()
                    .filter(r -> currentDate.equals(r.getCheckinDate()))
                    .findFirst()
                    .orElse(null);
            boolean hasRecord = record != null;
            boolean completed = hasRecord && Integer.valueOf(1).equals(record.getIsCompleted());
            int dayScore = hasRecord ? safeInt(record.getTotalScore()) : 0;
            int mood = hasRecord ? safeInt(record.getMood()) : 3;
            if (completed) completedDays++;
            totalScore += dayScore;
            days.add(CheckInMonthVO.DayVO.builder()
                    .date(currentDate)
                    .hasRecord(hasRecord)
                    .completed(completed)
                    .completedText(completed ? "已完成" : "未完成")
                    .totalScore(dayScore)
                    .mood(mood)
                    .moodText(moodText(mood))
                    .build());
        }

        saveMonthlyStat(dto.getUserId(), monthStart, completedDays, totalScore);

        return CheckInMonthVO.builder()
                .userId(dto.getUserId())
                .month(monthStart)
                .completedDays(completedDays)
                .totalScore(totalScore)
                .days(days)
                .build();
    }

    @Override
    public CheckInMilestoneVO getMilestoneOverview(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        int streakDays = countStreakDays(userId, LocalDate.now());
        List<CheckInMilestoneConfig> configs = checkInMilestoneConfigMapper.selectList(new LambdaQueryWrapper<CheckInMilestoneConfig>()
                .eq(CheckInMilestoneConfig::getStatus, 1)
                .isNull(CheckInMilestoneConfig::getDeletedAt)
                .orderByAsc(CheckInMilestoneConfig::getMilestoneDays));

        List<CheckInMilestoneVO.MilestoneVO> milestones = new ArrayList<>();
        int unlockedCount = 0;
        for (CheckInMilestoneConfig config : configs) {
            boolean unlocked = streakDays >= config.getMilestoneDays();
            if (unlocked) unlockedCount++;
            int remainingDays = Math.max(config.getMilestoneDays() - streakDays, 0);
            int progress = config.getMilestoneDays() <= 0 ? 0 : Math.min((int) Math.floor(streakDays * 100.0 / config.getMilestoneDays()), 100);
            LocalDate unlockedDate = unlocked ? LocalDate.now().minusDays(Math.max(0, config.getMilestoneDays() - 1L)) : null;
            String title = switch (config.getMilestoneDays()) {
                case 7 -> "完成基础养成";
                case 21 -> "形成稳定习惯";
                case 30 -> "达成自律进阶";
                case 100 -> "坚持百日成就";
                default -> config.getMilestoneName();
            };
            String subtitle = switch (config.getMilestoneDays()) {
                case 7 -> "连续 7 天，打开养成第一步";
                case 21 -> "连续 21 天，把习惯变成日常";
                case 30 -> "连续 30 天，进入自律进阶期";
                case 100 -> "连续 100 天，解锁长期坚持成就";
                default -> config.getRewardContent();
            };
            milestones.add(CheckInMilestoneVO.MilestoneVO.builder()
                    .milestoneDays(config.getMilestoneDays())
                    .milestoneName(title)
                    .rewardType(config.getRewardType())
                    .rewardContent(subtitle)
                    .unlocked(unlocked)
                    .unlockedDate(unlockedDate)
                    .remainingDays(remainingDays)
                    .progressPercent(progress)
                    .build());
        }

        return CheckInMilestoneVO.builder()
                .userId(userId)
                .streakDays(streakDays)
                .unlockedCount(unlockedCount)
                .totalCount(configs.size())
                .milestones(milestones)
                .build();
    }

    @Override
    @Transactional
    public CheckInMilestoneVO refreshMilestoneProgress(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate today = LocalDate.now();
        CheckInRecord todayRecord = checkInRecordMapper.selectOne(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, userId)
                .eq(CheckInRecord::getCheckinDate, today)
                .last("LIMIT 1"));
        if (todayRecord == null || !Integer.valueOf(1).equals(todayRecord.getIsCompleted())) {
            return getMilestoneOverview(userId);
        }
        return getMilestoneOverview(userId);
    }

    @Transactional
    public CheckInMoodVO saveTodayMood(CheckInMoodSaveDTO dto, boolean cover) {
        return saveTodayMood(dto);
    }

    private void saveMonthlyStat(Long userId, LocalDate monthStart, int completedDays, int totalScore) {
        CheckInMonthlyStat stat = checkInMonthlyStatMapper.selectOne(new LambdaQueryWrapper<CheckInMonthlyStat>()
                .eq(CheckInMonthlyStat::getUserId, userId)
                .eq(CheckInMonthlyStat::getStatMonth, monthStart)
                .last("LIMIT 1"));
        if (stat == null) {
            stat = new CheckInMonthlyStat();
            stat.setUserId(userId);
            stat.setStatMonth(monthStart);
            stat.setCompletedDays(completedDays);
            stat.setTotalScore(totalScore);
            checkInMonthlyStatMapper.insert(stat);
        } else {
            stat.setCompletedDays(completedDays);
            stat.setTotalScore(totalScore);
            checkInMonthlyStatMapper.updateById(stat);
        }
    }

    private void validateMood(Integer mood) {
        if (mood < 1 || mood > 5) {
            throw new IllegalArgumentException("mood 必须在 1~5 之间");
        }
    }

    private String moodText(Integer mood) {
        return switch (mood) {
            case 1 -> "愉悦";
            case 2 -> "平静";
            case 3 -> "一般";
            case 4 -> "疲惫";
            case 5 -> "低落";
            default -> "未知";
        };
    }

    private SolarTermVO toSolarTermVO(CurrentSolarTermDTO.SolarTermDTO dto) {
        if (dto == null) return null;
        return SolarTermVO.builder()
                .id(dto.getId())
                .termNo(dto.getTermNo())
                .termName(dto.getTermName())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .shortDesc(dto.getShortDesc())
                .longDesc(dto.getLongDesc())
                .build();
    }

    private int countStreakDays(Long userId, LocalDate today) {
        int streak = 0;
        LocalDate cursor = today;
        while (true) {
            CheckInRecord record = checkInRecordMapper.selectOne(new LambdaQueryWrapper<CheckInRecord>()
                    .eq(CheckInRecord::getUserId, userId)
                    .eq(CheckInRecord::getCheckinDate, cursor)
                    .eq(CheckInRecord::getIsCompleted, 1)
                    .last("LIMIT 1"));
            if (record == null) {
                break;
            }
            streak++;
            cursor = cursor.minusDays(1);
        }
        return streak;
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}
