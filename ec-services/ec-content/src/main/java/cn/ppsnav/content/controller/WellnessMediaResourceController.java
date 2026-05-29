package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.WellnessMediaResourceVO;
import cn.ppsnav.content.service.WellnessMediaResourceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/wellness-media")
@RequiredArgsConstructor
@Tag(name = "养生智库-媒体资源", description = "助眠音律、冥想引导音频查询")
public class WellnessMediaResourceController {

    private final WellnessMediaResourceService wellnessMediaResourceService;

    @GetMapping("/sleep-music")
    @Operation(summary = "查询所有助眠音律资源", description = "查询所有启用状态的助眠音律类资源")
    public Result<List<WellnessMediaResourceVO>> listSleepMusic() {
        return Result.success(wellnessMediaResourceService.listSleepMusic());
    }

    @GetMapping("/meditation-audio")
    @Operation(summary = "查询所有冥想引导音频资源", description = "查询所有启用状态的冥想引导音频类资源")
    public Result<List<WellnessMediaResourceVO>> listMeditationAudio() {
        return Result.success(wellnessMediaResourceService.listMeditationAudio());
    }
}
