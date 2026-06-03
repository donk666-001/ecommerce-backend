package community.controller;

import cn.ppsnav.common.core.result.Result;
import community.model.dto.WellnessNoteCommentPageQueryDTO;
import community.model.dto.WellnessNoteCommentSaveDTO;
import community.model.dto.WellnessNoteOtherPageQueryDTO;
import community.model.dto.WellnessNotePageQueryDTO;
import community.model.dto.WellnessNotePublishDTO;
import community.model.vo.WellnessNoteCommentPageVO;
import community.model.vo.WellnessNoteCommentVO;
import community.model.vo.WellnessNotePageVO;
import community.model.vo.WellnessNoteVO;
import community.service.WellnessNoteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
@RequestMapping("/wellness-notes")
@RequiredArgsConstructor
@Tag(name = "元气社区-养生笔记", description = "发布与分页浏览养生心得笔记")
public class WellnessNoteController {

    private final WellnessNoteService wellnessNoteService;

    @PostMapping
    @Operation(summary = "发布养生笔记", description = "用户发布一篇养生心得笔记，支持封面和多资源")
    public Result<WellnessNoteVO> publish(@RequestBody WellnessNotePublishDTO dto) {
        return Result.success(wellnessNoteService.publish(dto));
    }

    @GetMapping("/page")
    @Operation(summary = "分页获取全部笔记", description = "按最新顺序分页获取所有养生笔记，可按类型筛选")
    public Result<WellnessNotePageVO> page(WellnessNotePageQueryDTO dto) {
        return Result.success(wellnessNoteService.page(dto));
    }

    @GetMapping("/page/others")
    @Operation(summary = "分页获取其他人笔记", description = "按最新顺序分页获取其他用户发布的养生笔记，可按类型筛选并排除自己")
    public Result<WellnessNotePageVO> pageOthers(WellnessNoteOtherPageQueryDTO dto) {
        return Result.success(wellnessNoteService.pageOthers(dto));
    }

    @GetMapping("/{id}")
    @Operation(summary = "笔记详情", description = "根据笔记ID查询笔记详情和资源列表")
    public Result<WellnessNoteVO> detail(@Parameter(description = "笔记ID") @PathVariable Long id) {
        return Result.success(wellnessNoteService.detail(id));
    }

    @GetMapping("/comment/page")
    @Operation(summary = "笔记评论分页", description = "分页查询某篇笔记的评论列表")
    public Result<WellnessNoteCommentPageVO> commentPage(WellnessNoteCommentPageQueryDTO dto) {
        return Result.success(wellnessNoteService.commentPage(dto));
    }

    @PostMapping("/comment")
    @Operation(summary = "发布笔记评论", description = "对笔记发布评论")
    public Result<WellnessNoteCommentVO> comment(@RequestBody WellnessNoteCommentSaveDTO dto) {
        return Result.success(wellnessNoteService.comment(dto));
    }

    @DeleteMapping("/comment/{id}")
    @Operation(summary = "删除笔记评论", description = "按评论ID删除自己的评论")
    public Result<WellnessNoteCommentVO> deleteComment(@PathVariable Long id, @RequestParam Long userId) {
        return Result.success(wellnessNoteService.deleteComment(id, userId));
    }
}
