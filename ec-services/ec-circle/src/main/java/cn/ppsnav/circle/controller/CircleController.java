package cn.ppsnav.circle.controller;

import cn.ppsnav.circle.model.vo.SolarTermVO;
import cn.ppsnav.circle.service.CircleService;
import cn.ppsnav.common.core.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 圈内首页控制器 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/circle")
@Tag(name = "名医健康圈-圈内首页", description = "节气信息等圈内首页接口")
public class CircleController {

    private final CircleService circleService;

    @GetMapping("/solar-term/current")
    @Operation(summary = "当前节气", description = "根据服务器当天日期自动返回当前节气名称、背景渐变色及养生文案")
    public Result<SolarTermVO> getCurrentSolarTerm() {
        return Result.success(circleService.getCurrentSolarTerm());
    }
}
