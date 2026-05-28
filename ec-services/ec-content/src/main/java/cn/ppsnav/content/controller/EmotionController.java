package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.dto.EmotionRecordCreateDTO;
import cn.ppsnav.content.model.vo.Emotion17DaysVO;
import cn.ppsnav.content.model.vo.EmotionRecordVO;
import cn.ppsnav.content.service.EmotionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/emotion")
@RequiredArgsConstructor
@Tag(name = "养生智库-情绪疗愈", description = "情绪记录新增和近17日统计")
public class EmotionController {

    private final EmotionService emotionService;

    @PostMapping("/record")
    @Operation(summary = "新增情绪记录", description = "记录某一天的情绪分值和备注")
    public Result<EmotionRecordVO> create(@RequestBody EmotionRecordCreateDTO request) {
        return Result.success(emotionService.createEmotionRecord(request));
    }

    @GetMapping("/last-17-days")
    @Operation(summary = "查询近17日情绪", description = "查询最近17天的情绪记录并计算平均值和对应文字")
    public Result<Emotion17DaysVO> last17Days(@RequestParam("userId") Long userId) {
        return Result.success(emotionService.getLast17Days(userId));
    }
}
