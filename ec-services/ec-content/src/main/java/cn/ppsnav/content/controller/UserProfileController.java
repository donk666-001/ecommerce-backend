package cn.ppsnav.content.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.content.model.vo.UserProfileVO;
import cn.ppsnav.content.service.UserProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/profile")
@RequiredArgsConstructor
@Tag(name = "个性推荐-用户画像", description = "基于节气、体质、经期、睡眠生成用户画像")
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping("/{userId}")
    @Operation(summary = "生成用户画像", description = "根据最近30条节气、体质、经期、睡眠数据生成用户画像")
    public Result<UserProfileVO> getUserProfile(@PathVariable Long userId) {
        return Result.success(userProfileService.getUserProfile(userId));
    }
}
