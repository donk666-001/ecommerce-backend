package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.MenstrualHealthPlanMapper;
import cn.ppsnav.content.mapper.MenstrualRecordItemMapper;
import cn.ppsnav.content.mapper.MenstrualRecordMapper;
import cn.ppsnav.content.model.dto.MenstrualCalendarQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualDayDetailQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordCreateDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordUpdateDTO;
import cn.ppsnav.content.model.entity.MenstrualHealthPlan;
import cn.ppsnav.content.model.entity.MenstrualRecord;
import cn.ppsnav.content.model.entity.MenstrualRecordItem;
import cn.ppsnav.content.model.enums.MenstrualBodyStatus;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import cn.ppsnav.content.model.enums.MenstrualPainLevel;
import cn.ppsnav.content.model.vo.MenstrualCalendarVO;
import cn.ppsnav.content.model.vo.MenstrualDayDetailVO;
import cn.ppsnav.content.model.vo.MenstrualPredictVO;
import cn.ppsnav.content.model.vo.MenstrualRecordCreateVO;
import cn.ppsnav.content.model.vo.MenstrualRecordUpdateVO;
import cn.ppsnav.content.service.MenstrualService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Period;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MenstrualServiceImpl implements MenstrualService {

    private static final int MIN_CYCLES_FOR_PREDICTION = 3;

    private final MenstrualRecordMapper menstrualRecordMapper;
    private final MenstrualRecordItemMapper menstrualRecordItemMapper;
    private final MenstrualHealthPlanMapper menstrualHealthPlanMapper;

    @Override
    @Transactional
    public MenstrualRecordCreateVO createRecord(MenstrualRecordCreateDTO dto) {
        validateCreate(dto);
        MenstrualRecord exist = menstrualRecordMapper.selectOne(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, dto.getUserId())
                .eq(MenstrualRecord::getRecordDate, dto.getRecordDate()));
        if (exist != null) {
            throw new IllegalStateException("当天经期记录已存在，请使用更新逻辑");
        }

        MenstrualRecord record = new MenstrualRecord();
        record.setUserId(dto.getUserId());
        record.setRecordDate(dto.getRecordDate());
        record.setCyclePhase(dto.getCyclePhase());
        record.setBodyStatus(firstBodyStatus(dto.getBodyStatuses()));
        record.setPainLevel(firstPainLevel(dto.getBodyStatuses()));
        menstrualRecordMapper.insert(record);

        for (MenstrualRecordCreateDTO.BodyStatusItemDTO item : dto.getBodyStatuses()) {
            MenstrualRecordItem detail = new MenstrualRecordItem();
            detail.setRecordId(record.getId());
            detail.setBodyStatus(item.getBodyStatus());
            detail.setPainLevel(item.getPainLevel());
            menstrualRecordItemMapper.insert(detail);
        }

        return MenstrualRecordCreateVO.builder()
                .userId(dto.getUserId())
                .recordDate(dto.getRecordDate())
                .cyclePhase(dto.getCyclePhase())
                .bodyStatuses(dto.getBodyStatuses().stream().map(i -> MenstrualRecordCreateVO.BodyStatusItemVO.builder()
                        .bodyStatus(i.getBodyStatus())
                        .painLevel(i.getPainLevel())
                        .build()).toList())
                .build();
    }

    @Override
    @Transactional
    public MenstrualRecordUpdateVO updateRecord(MenstrualRecordUpdateDTO dto) {
        validateUpdate(dto);

        MenstrualRecord record = menstrualRecordMapper.selectById(dto.getId());
        if (record == null) {
            throw new IllegalArgumentException("经期记录不存在，id=" + dto.getId());
        }
        if (!record.getUserId().equals(dto.getUserId())) {
            throw new IllegalArgumentException("无权限修改他人的经期记录");
        }

        MenstrualRecord duplicate = menstrualRecordMapper.selectOne(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, dto.getUserId())
                .eq(MenstrualRecord::getRecordDate, dto.getRecordDate())
                .ne(MenstrualRecord::getId, dto.getId()));
        if (duplicate != null) {
            throw new IllegalStateException("当天经期记录已存在，请勿重复修改到同一天");
        }

        record.setRecordDate(dto.getRecordDate());
        record.setCyclePhase(dto.getCyclePhase());
        record.setBodyStatus(firstBodyStatus(dto.getBodyStatuses()));
        record.setPainLevel(firstPainLevel(dto.getBodyStatuses()));
        menstrualRecordMapper.updateById(record);

        menstrualRecordItemMapper.delete(new LambdaQueryWrapper<MenstrualRecordItem>().eq(MenstrualRecordItem::getRecordId, record.getId()));
        for (MenstrualRecordCreateDTO.BodyStatusItemDTO item : dto.getBodyStatuses()) {
            MenstrualRecordItem detail = new MenstrualRecordItem();
            detail.setRecordId(record.getId());
            detail.setBodyStatus(item.getBodyStatus());
            detail.setPainLevel(item.getPainLevel());
            menstrualRecordItemMapper.insert(detail);
        }

        return MenstrualRecordUpdateVO.builder()
                .id(record.getId())
                .userId(record.getUserId())
                .recordDate(record.getRecordDate())
                .cyclePhase(record.getCyclePhase())
                .bodyStatuses(dto.getBodyStatuses().stream().map(i -> MenstrualRecordUpdateVO.BodyStatusItemVO.builder()
                        .bodyStatus(i.getBodyStatus())
                        .painLevel(i.getPainLevel())
                        .build()).toList())
                .build();
    }

    @Override
    public MenstrualCalendarVO getCalendar(MenstrualCalendarQueryDTO dto) {
        validateCalendar(dto);
        YearMonth ym = YearMonth.of(dto.getYear(), dto.getMonth());
        LocalDate monthStart = ym.atDay(1);
        LocalDate monthEnd = ym.atEndOfMonth();
        LocalDate calendarStart = monthStart.with(DayOfWeek.MONDAY);
        while (calendarStart.isAfter(monthStart)) calendarStart = calendarStart.minusDays(7);
        LocalDate calendarEnd = monthEnd.with(DayOfWeek.SUNDAY);
        while (calendarEnd.isBefore(monthEnd)) calendarEnd = calendarEnd.plusDays(7);

        List<MenstrualRecord> records = menstrualRecordMapper.selectList(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, dto.getUserId())
                .between(MenstrualRecord::getRecordDate, calendarStart, calendarEnd));
        Map<LocalDate, MenstrualRecord> recordMap = records.stream().collect(Collectors.toMap(MenstrualRecord::getRecordDate, r -> r));

        List<MenstrualCalendarVO.DayVO> days = new ArrayList<>();
        for (LocalDate d = calendarStart; !d.isAfter(calendarEnd); d = d.plusDays(1)) {
            MenstrualRecord r = recordMap.get(d);
            days.add(MenstrualCalendarVO.DayVO.builder()
                    .date(d)
                    .currentMonth(!d.isBefore(monthStart) && !d.isAfter(monthEnd))
                    .hasRecord(r != null)
                    .cyclePhase(r == null ? null : r.getCyclePhase())
                    .bodyStatus(r == null ? null : r.getBodyStatus())
                    .painLevel(r == null ? null : r.getPainLevel())
                    .dayLabel(labelOf(r))
                    .build());
        }

        return MenstrualCalendarVO.builder()
                .year(dto.getYear())
                .month(dto.getMonth())
                .monthStart(monthStart)
                .monthEnd(monthEnd)
                .calendarStart(calendarStart)
                .calendarEnd(calendarEnd)
                .days(days)
                .build();
    }

    @Override
    public MenstrualDayDetailVO getDayDetail(MenstrualDayDetailQueryDTO dto) {
        if (dto.getUserId() == null || dto.getDate() == null) {
            throw new IllegalArgumentException("userId/date 不能为空");
        }
        MenstrualRecord record = menstrualRecordMapper.selectOne(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, dto.getUserId())
                .eq(MenstrualRecord::getRecordDate, dto.getDate())
                .last("LIMIT 1"));

        List<MenstrualRecordItem> items = record == null ? List.of() : menstrualRecordItemMapper.selectList(new LambdaQueryWrapper<MenstrualRecordItem>()
                .eq(MenstrualRecordItem::getRecordId, record.getId())
                .orderByAsc(MenstrualRecordItem::getId));

        List<MenstrualHealthPlan> plans = record == null
                ? List.of()
                : menstrualHealthPlanMapper.selectList(new LambdaQueryWrapper<MenstrualHealthPlan>()
                .eq(MenstrualHealthPlan::getCyclePhase, record.getCyclePhase())
                .eq(MenstrualHealthPlan::getStatus, 1)
                .orderByAsc(MenstrualHealthPlan::getSortOrder));

        return MenstrualDayDetailVO.builder()
                .date(dto.getDate())
                .hasRecord(record != null)
                .cyclePhase(record == null ? null : record.getCyclePhase())
                .bodyStatus(record == null ? null : record.getBodyStatus())
                .painLevel(record == null ? null : record.getPainLevel())
                .bodyStatuses(items.stream().map(i -> MenstrualDayDetailVO.BodyStatusItemVO.builder()
                        .bodyStatus(i.getBodyStatus())
                        .painLevel(i.getPainLevel())
                        .build()).toList())
                .recommendations(plans.stream().map(p -> MenstrualDayDetailVO.MenstrualHealthPlanVO.builder()
                        .id(p.getId())
                        .cyclePhase(p.getCyclePhase())
                        .planName(p.getPlanName())
                        .planContent(p.getPlanContent())
                        .sortOrder(p.getSortOrder())
                        .build()).toList())
                .build();
    }

    @Override
    public MenstrualPredictVO predict(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("userId 不能为空");
        }

        List<MenstrualRecord> periodStarts = menstrualRecordMapper.selectList(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, userId)
                .eq(MenstrualRecord::getCyclePhase, MenstrualCyclePhase.MENSTRUAL.getCode())
                .orderByAsc(MenstrualRecord::getRecordDate));

        if (periodStarts.isEmpty()) {
            throw new IllegalArgumentException("暂无足够经期记录，无法预测");
        }

        List<MenstrualPredictVO.CycleHistoryVO> histories = new ArrayList<>();
        List<Integer> cycleDaysList = new ArrayList<>();
        for (int i = 0; i < periodStarts.size(); i++) {
            MenstrualRecord cur = periodStarts.get(i);
            Integer cycleDays = null;
            if (i > 0) {
                MenstrualRecord prev = periodStarts.get(i - 1);
                cycleDays = (int) Period.between(prev.getRecordDate(), cur.getRecordDate()).getDays();
                cycleDaysList.add(cycleDays);
            }
            histories.add(MenstrualPredictVO.CycleHistoryVO.builder()
                    .startDate(cur.getRecordDate())
                    .cycleDays(cycleDays)
                    .build());
        }

        LocalDate lastStart = periodStarts.get(periodStarts.size() - 1).getRecordDate();
        int averageCycleDays = cycleDaysList.isEmpty() ? 28 : (int) Math.round(cycleDaysList.stream().mapToInt(Integer::intValue).average().orElse(28));
        int averagePeriodDays = estimatePeriodDays(userId);
        LocalDate nextStart = lastStart.plusDays(averageCycleDays);
        LocalDate nextEnd = nextStart.plusDays(Math.max(averagePeriodDays - 1, 0));

        double confidenceScore = calculateConfidenceScore(cycleDaysList, averageCycleDays);
        String confidenceLevel = confidenceScore >= 0.85 ? "HIGH" : confidenceScore >= 0.65 ? "MEDIUM" : "LOW";

        return MenstrualPredictVO.builder()
                .userId(userId)
                .lastPeriodStartDate(lastStart)
                .predictedNextPeriodStartDate(nextStart)
                .predictedNextPeriodEndDate(nextEnd)
                .averageCycleDays(averageCycleDays)
                .averagePeriodDays(averagePeriodDays)
                .confidenceLevel(confidenceLevel)
                .confidenceScore(confidenceScore)
                .historyCycles(histories)
                .build();
    }

    private int estimatePeriodDays(Long userId) {
        List<MenstrualRecord> records = menstrualRecordMapper.selectList(new LambdaQueryWrapper<MenstrualRecord>()
                .eq(MenstrualRecord::getUserId, userId)
                .eq(MenstrualRecord::getCyclePhase, MenstrualCyclePhase.MENSTRUAL.getCode())
                .orderByAsc(MenstrualRecord::getRecordDate));
        return records.isEmpty() ? 5 : 5;
    }

    private double calculateConfidenceScore(List<Integer> cycles, int avg) {
        if (cycles.size() < MIN_CYCLES_FOR_PREDICTION - 1) {
            return 0.5;
        }
        double variance = cycles.stream().mapToDouble(c -> Math.pow(c - avg, 2)).average().orElse(0);
        double std = Math.sqrt(variance);
        double score = 1.0 - Math.min(std / 10.0, 0.5);
        return Math.max(0.5, Math.min(0.99, score));
    }

    private Integer firstBodyStatus(MenstrualRecordCreateDTO dto) {
        return dto.getBodyStatuses().get(0).getBodyStatus();
    }

    private Integer firstBodyStatus(List<MenstrualRecordCreateDTO.BodyStatusItemDTO> bodyStatuses) {
        return bodyStatuses.get(0).getBodyStatus();
    }

    private Integer firstPainLevel(MenstrualRecordCreateDTO dto) {
        return dto.getBodyStatuses().get(0).getPainLevel();
    }

    private Integer firstPainLevel(List<MenstrualRecordCreateDTO.BodyStatusItemDTO> bodyStatuses) {
        return bodyStatuses.get(0).getPainLevel();
    }

    private String labelOf(MenstrualRecord r) {
        if (r == null) return "";
        return MenstrualCyclePhase.toText(r.getCyclePhase());
    }

    private void validateCreate(MenstrualRecordCreateDTO dto) {
        if (dto.getUserId() == null || dto.getRecordDate() == null || dto.getCyclePhase() == null || dto.getBodyStatuses() == null || dto.getBodyStatuses().isEmpty()) {
            throw new IllegalArgumentException("userId/recordDate/cyclePhase/bodyStatuses 不能为空");
        }
        MenstrualCyclePhase.fromCode(dto.getCyclePhase());
        for (MenstrualRecordCreateDTO.BodyStatusItemDTO item : dto.getBodyStatuses()) {
            if (item.getBodyStatus() == null || item.getPainLevel() == null) {
                throw new IllegalArgumentException("bodyStatuses 中 bodyStatus/painLevel 不能为空");
            }
            MenstrualBodyStatus.fromCode(item.getBodyStatus());
            MenstrualPainLevel.fromCode(item.getPainLevel());
        }
    }

    private void validateUpdate(MenstrualRecordUpdateDTO dto) {
        if (dto.getUserId() == null || dto.getRecordDate() == null || dto.getCyclePhase() == null || dto.getBodyStatuses() == null || dto.getBodyStatuses().isEmpty()) {
            throw new IllegalArgumentException("userId/recordDate/cyclePhase/bodyStatuses 不能为空");
        }
        MenstrualCyclePhase.fromCode(dto.getCyclePhase());
        for (MenstrualRecordCreateDTO.BodyStatusItemDTO item : dto.getBodyStatuses()) {
            if (item.getBodyStatus() == null || item.getPainLevel() == null) {
                throw new IllegalArgumentException("bodyStatuses 中 bodyStatus/painLevel 不能为空");
            }
            MenstrualBodyStatus.fromCode(item.getBodyStatus());
            MenstrualPainLevel.fromCode(item.getPainLevel());
        }
    }

    private void validateCalendar(MenstrualCalendarQueryDTO dto) {
        if (dto.getUserId() == null || dto.getYear() == null || dto.getMonth() == null) {
            throw new IllegalArgumentException("userId/year/month 不能为空");
        }
        if (dto.getMonth() < 1 || dto.getMonth() > 12) {
            throw new IllegalArgumentException("month 必须在 1~12 之间");
        }
    }
}
