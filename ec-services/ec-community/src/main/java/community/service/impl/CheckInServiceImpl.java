package community.service.impl;

import cn.ppsnav.api.content.client.ContentFeignClient;
import cn.ppsnav.api.content.dto.CurrentSolarTermDTO;
import cn.ppsnav.common.core.result.Result;
import community.mapper.CheckInDailyContentMapper;
import community.mapper.CheckInRecordItemMapper;
import community.mapper.CheckInRecordMapper;
import community.model.dto.CheckInSubmitDTO;
import community.model.entity.CheckInDailyContent;
import community.model.entity.CheckInRecord;
import community.model.entity.CheckInRecordItem;
import community.model.vo.CheckInSubmitVO;
import community.model.vo.CheckInTodayOverviewVO;
import community.model.vo.SolarTermVO;
import community.service.CheckInService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CheckInServiceImpl implements CheckInService {

    private final ContentFeignClient contentFeignClient;
    private final CheckInRecordMapper checkInRecordMapper;
    private final CheckInDailyContentMapper checkInDailyContentMapper;
    private final CheckInRecordItemMapper checkInRecordItemMapper;

    @Override
    public CheckInTodayOverviewVO getTodayOverview(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        LocalDate today = LocalDate.now();
        Result<CurrentSolarTermDTO> solarResult = contentFeignClient.getCurrentSolarTermData();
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
    public CheckInSubmitVO submitToday(CheckInSubmitDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }
        LocalDate checkinDate = dto.getCheckinDate() == null ? LocalDate.now() : dto.getCheckinDate();
        if (dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new IllegalArgumentException("items 不能为空");
        }

        CheckInRecord existing = checkInRecordMapper.selectOne(new LambdaQueryWrapper<CheckInRecord>()
                .eq(CheckInRecord::getUserId, dto.getUserId())
                .eq(CheckInRecord::getCheckinDate, checkinDate)
                .last("LIMIT 1"));
        if (existing != null && Integer.valueOf(1).equals(existing.getIsCompleted())) {
            throw new IllegalStateException("当天打卡已提交且完成，不允许重复提交");
        }

        List<CheckInSubmitDTO.ItemDTO> items = dto.getItems();
        List<CheckInDailyContent> currentContents = checkInDailyContentMapper.selectList(new LambdaQueryWrapper<CheckInDailyContent>()
                .eq(CheckInDailyContent::getUserId, dto.getUserId())
                .isNull(CheckInDailyContent::getDeletedAt)
                .orderByAsc(CheckInDailyContent::getSortOrder)
                .orderByAsc(CheckInDailyContent::getId));

        Map<String, CheckInDailyContent> contentMap = currentContents.stream()
                .collect(Collectors.toMap(CheckInDailyContent::getTargetTitle, c -> c, (a, b) -> a));

        if (existing == null) {
            existing = new CheckInRecord();
            existing.setUserId(dto.getUserId());
            existing.setCheckinDate(checkinDate);
            checkInRecordMapper.insert(existing);
        }

        checkInRecordItemMapper.delete(new LambdaQueryWrapper<CheckInRecordItem>()
                .eq(CheckInRecordItem::getRecordId, existing.getId()));

        int completedCount = 0;
        int totalScore = 0;
        int totalCount = items.size();
        List<CheckInSubmitVO.ItemVO> itemVOs = new ArrayList<>();

        for (CheckInSubmitDTO.ItemDTO item : items) {
            if (item.getTaskCode() == null || item.getTargetTitle() == null || item.getContent() == null) {
                throw new IllegalArgumentException("items 中 taskCode/targetTitle/content 不能为空");
            }
            int status = item.getStatus() == null ? 0 : item.getStatus();
            int currentValue = item.getCurrentValue() == null ? 0 : item.getCurrentValue();
            int targetValue = item.getTargetValue() == null ? 1 : item.getTargetValue();
            boolean itemCompleted = status == 1;
            int score = itemCompleted ? 10 : 0;
            if (itemCompleted) {
                completedCount++;
                totalScore += score;
            }

            CheckInDailyContent content = contentMap.get(item.getTargetTitle());
            if (content == null) {
                content = new CheckInDailyContent();
                content.setUserId(dto.getUserId());
                content.setTargetTitle(item.getTargetTitle());
                content.setContent(item.getContent());
                content.setStatus(status);
                content.setSortOrder(currentContents.size() + 1);
                checkInDailyContentMapper.insert(content);
            } else {
                content.setContent(item.getContent());
                content.setStatus(status);
                checkInDailyContentMapper.updateById(content);
            }

            CheckInRecordItem recordItem = new CheckInRecordItem();
            recordItem.setRecordId(existing.getId());
            recordItem.setTaskCode(item.getTaskCode());
            recordItem.setTaskName(item.getTargetTitle());
            recordItem.setTargetValue(targetValue);
            recordItem.setCurrentValue(currentValue);
            recordItem.setIsCompleted(itemCompleted ? 1 : 0);
            recordItem.setScore(score);
            checkInRecordItemMapper.insert(recordItem);

            itemVOs.add(CheckInSubmitVO.ItemVO.builder()
                    .taskCode(item.getTaskCode())
                    .targetTitle(item.getTargetTitle())
                    .content(item.getContent())
                    .targetValue(targetValue)
                    .currentValue(currentValue)
                    .status(status)
                    .completed(itemCompleted)
                    .score(score)
                    .build());
        }

        existing.setCompletedCount(completedCount);
        existing.setTotalCount(totalCount);
        existing.setTotalScore(totalScore);
        existing.setIsCompleted(completedCount == totalCount ? 1 : 0);
        checkInRecordMapper.updateById(existing);

        return CheckInSubmitVO.builder()
                .userId(dto.getUserId())
                .checkinDate(checkinDate)
                .success(true)
                .completed(completedCount == totalCount)
                .completedCount(completedCount)
                .totalCount(totalCount)
                .totalScore(totalScore)
                .items(itemVOs)
                .build();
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
