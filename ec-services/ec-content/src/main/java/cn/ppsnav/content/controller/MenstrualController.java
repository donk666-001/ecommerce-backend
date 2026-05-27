package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.MenstrualCalendarQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualDayDetailQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualPredictQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordCreateDTO;
import cn.ppsnav.content.model.vo.MenstrualCalendarVO;
import cn.ppsnav.content.model.vo.MenstrualDayDetailVO;
import cn.ppsnav.content.model.vo.MenstrualPredictVO;
import cn.ppsnav.content.model.vo.MenstrualRecordCreateVO;
import cn.ppsnav.content.service.MenstrualService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/menstrual")
@RequiredArgsConstructor
public class MenstrualController {

    private final MenstrualService menstrualService;

    @PostMapping("/record")
    public Result<MenstrualRecordCreateVO> createRecord(@RequestBody MenstrualRecordCreateDTO request) {
        return Result.success(menstrualService.createRecord(request));
    }

    @GetMapping("/calendar")
    public Result<MenstrualCalendarVO> calendar(@RequestParam Long userId,
                                                @RequestParam Integer year,
                                                @RequestParam Integer month) {
        MenstrualCalendarQueryDTO dto = new MenstrualCalendarQueryDTO();
        dto.setUserId(userId);
        dto.setYear(year);
        dto.setMonth(month);
        return Result.success(menstrualService.getCalendar(dto));
    }

    @GetMapping("/day-detail")
    public Result<MenstrualDayDetailVO> dayDetail(@RequestParam Long userId,
                                                  @RequestParam LocalDate date) {
        MenstrualDayDetailQueryDTO dto = new MenstrualDayDetailQueryDTO();
        dto.setUserId(userId);
        dto.setDate(date);
        return Result.success(menstrualService.getDayDetail(dto));
    }

    @GetMapping("/predict")
    public Result<MenstrualPredictVO> predict(@RequestParam Long userId) {
        MenstrualPredictQueryDTO dto = new MenstrualPredictQueryDTO();
        dto.setUserId(userId);
        return Result.success(menstrualService.predict(dto));
    }
}
