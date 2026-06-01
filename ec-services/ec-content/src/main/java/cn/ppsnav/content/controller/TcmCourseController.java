package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.TcmCourseVO;
import cn.ppsnav.content.service.TcmCourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tcm-course")
@RequiredArgsConstructor
@Tag(name = "养生智库-中医课程", description = "获取中医课程，并按用户体质优先排序")
public class TcmCourseController {

    private final TcmCourseService tcmCourseService;

    @GetMapping("/recommended")
    @Operation(summary = "获取中医课程推荐", description = "根据用户体质、经期和睡眠状态对中医课程进行优先排序")
    public Result<List<TcmCourseVO>> recommended(@Parameter(description = "用户ID") @RequestParam Long userId) {
        return Result.success(tcmCourseService.listForUserProfile(userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "根据ID获取中医课程详情", description = "根据课程ID获取单个中医课程的详细信息")
    public Result<TcmCourseVO> detail(@Parameter(description = "课程ID") @PathVariable Long id) {
        return Result.success(tcmCourseService.getById(id));
    }
}
