package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.MenstrualCalendarQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualDayDetailQueryDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordCreateDTO;
import cn.ppsnav.content.model.dto.MenstrualRecordUpdateDTO;
import cn.ppsnav.content.model.vo.MenstrualCalendarVO;
import cn.ppsnav.content.model.vo.MenstrualDayDetailVO;
import cn.ppsnav.content.model.vo.MenstrualPredictVO;
import cn.ppsnav.content.model.vo.MenstrualRecordCreateVO;
import cn.ppsnav.content.model.vo.MenstrualRecordUpdateVO;
import cn.ppsnav.content.service.MenstrualService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/menstrual")
@RequiredArgsConstructor
@Tag(name = "养生智库-经期管理", description = "经期记录、修改记录、月历、日详情、经期预测")
public class MenstrualController {

    private final MenstrualService menstrualService;

    @PostMapping("/record")
    @Operation(summary = "新增经期记录", description = "记录某天的经期阶段、多个身体状态和各自痛苦程度")
    public Result<MenstrualRecordCreateVO> createRecord(@RequestBody MenstrualRecordCreateDTO request) {
        return Result.success(menstrualService.createRecord(request));
    }

    @PutMapping("/record")
    @Operation(summary = "修改经期记录", description = "根据记录ID修改某天的经期阶段、多个身体状态和各自痛苦程度")
    public Result<MenstrualRecordUpdateVO> updateRecord(@RequestBody MenstrualRecordUpdateDTO request) {
        return Result.success(menstrualService.updateRecord(request));
    }

    @GetMapping("/calendar")
    @Operation(summary = "查询经期月历", description = "根据用户ID和年月查询整个月历及经期状态")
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
    @Operation(summary = "查询经期日详情", description = "根据用户ID和日期查询当日经期详情及推荐方案")
    public Result<MenstrualDayDetailVO> dayDetail(@RequestParam Long userId,
                                                  @RequestParam LocalDate date) {
        MenstrualDayDetailQueryDTO dto = new MenstrualDayDetailQueryDTO();
        dto.setUserId(userId);
        dto.setDate(date);
        return Result.success(menstrualService.getDayDetail(dto));
    }

    @GetMapping("/predict")
    @Operation(summary = "预测下次经期", description = "根据历史经期开始日预测下次经期开始时间、结束时间和置信度")
    public Result<MenstrualPredictVO> predict(@RequestParam Long userId) {
        return Result.success(menstrualService.predict(userId));
    }
}
