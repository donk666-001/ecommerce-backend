package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.WellnessDynamicCommentPageQueryDTO;
import community.model.dto.WellnessDynamicCommentSaveDTO;
import community.model.dto.WellnessDynamicPageQueryDTO;
import community.model.dto.WellnessDynamicPublishDTO;
import community.model.vo.WellnessDynamicCommentPageVO;
import community.model.vo.WellnessDynamicCommentVO;
import community.model.vo.WellnessDynamicPageVO;
import community.model.vo.WellnessDynamicVO;
import community.service.WellnessDynamicService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/wellness-dynamics")
@RequiredArgsConstructor
@Tag(name = "元气社区-养生动态", description = "发布、浏览、详情、评论与删除养生动态")
public class WellnessDynamicController {

    private final WellnessDynamicService wellnessDynamicService;

    @PostMapping
    @Operation(summary = "发布养生动态", description = "用户发布一条养生动态，支持多资源")
    public Result<WellnessDynamicVO> publish(@RequestBody WellnessDynamicPublishDTO dto) {
        return Result.success(wellnessDynamicService.publish(dto));
    }

    @GetMapping("/page")
    @Operation(summary = "分页获取养生动态", description = "按最新顺序分页获取养生动态，可按类型筛选")
    public Result<WellnessDynamicPageVO> page(WellnessDynamicPageQueryDTO dto) {
        return Result.success(wellnessDynamicService.page(dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "动态详情", description = "根据动态ID查询动态详情和资源列表")
    public Result<WellnessDynamicVO> detail(@PathVariable Long id) {
        return Result.success(wellnessDynamicService.detail(id));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除动态", description = "按动态ID删除自己的动态")
    public Result<WellnessDynamicVO> delete(@PathVariable Long id, @RequestParam Long userId) {
        return Result.success(wellnessDynamicService.delete(id, userId));
    }

    @PostMapping("/comment")
    @Operation(summary = "发布动态评论", description = "对动态发布评论，支持回复父评论")
    public Result<WellnessDynamicCommentVO> comment(@RequestBody WellnessDynamicCommentSaveDTO dto) {
        return Result.success(wellnessDynamicService.comment(dto));
    }

    @GetMapping("/comment/page")
    @Operation(summary = "动态评论分页", description = "分页查询某条动态的评论列表")
    public Result<WellnessDynamicCommentPageVO> commentPage(WellnessDynamicCommentPageQueryDTO dto) {
        return Result.success(wellnessDynamicService.commentPage(dto));
    }
}
