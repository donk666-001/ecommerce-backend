package cn.ppsnav.content.service.impl;

import cn.ppsnav.content.mapper.MenstrualHealthPlanMapper;
import cn.ppsnav.content.mapper.MenstrualRecordItemMapper;
import cn.ppsnav.content.mapper.MenstrualRecordMapper;
import cn.ppsnav.content.model.dto.MenstrualCalendarQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualDayDetailQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordCreateDTO;
import cn.ppsnav.content.model.entity.MenstrualHealthPlan;
import cn.ppsnav.content.model.entity.MenstrualRecord;
import cn.ppsnav.content.model.entity.MenstrualRecordItem;
import cn.ppsnav.content.model.vo.MenstrualCalendarVO;
import cn.ppsnav.content.model.vo.MenstrualDayDetailVO;
import cn.ppsnav.content.model.vo.MenstrualRecordCreateVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MenstrualServiceImpl implements cn.ppsnav.content.service.MenstrualService {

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
        record.setBodyStatus(firstBodyStatus(dto));
        record.setPainLevel(firstPainLevel(dto));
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

    private Integer firstBodyStatus(MenstrualRecordCreateDTO dto) {
        return dto.getBodyStatuses().get(0).getBodyStatus();
    }

    private Integer firstPainLevel(MenstrualRecordCreateDTO dto) {
        return dto.getBodyStatuses().get(0).getPainLevel();
    }

    private String labelOf(MenstrualRecord r) {
        if (r == null) return "";
        return switch (r.getCyclePhase()) {
            case 1 -> "经期";
            case 2 -> "排卵期";
            case 3 -> "安全期";
            case 4 -> "预测经期";
            case 5 -> "经前期";
            case 6 -> "经后恢复期";
            default -> "";
        };
    }

    private void validateCreate(MenstrualRecordCreateDTO dto) {
        if (dto.getUserId() == null || dto.getRecordDate() == null || dto.getCyclePhase() == null || dto.getBodyStatuses() == null || dto.getBodyStatuses().isEmpty()) {
            throw new IllegalArgumentException("userId/recordDate/cyclePhase/bodyStatuses 不能为空");
        }
        for (MenstrualRecordCreateDTO.BodyStatusItemDTO item : dto.getBodyStatuses()) {
            if (item.getBodyStatus() == null || item.getPainLevel() == null) {
                throw new IllegalArgumentException("bodyStatuses 中 bodyStatus/painLevel 不能为空");
            }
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
