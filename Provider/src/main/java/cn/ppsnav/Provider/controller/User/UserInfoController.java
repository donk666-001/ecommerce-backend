package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/info")
@Tag(name = "用户-信息管理", description = "用户信息的增删改查")
public class UserInfoController {

    @GetMapping("/{id}")
    @Operation(summary = "获取用户信息", description = "根据ID获取用户详细信息", tags = {"信息管理"})
    public Response.Stream<Object> getUserInfo(@PathVariable Long id) {
        return new Response.Stream<>().success().setMessage("获取用户信息成功");
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新用户信息", description = "更新用户详细信息", tags = {"信息管理"})
    public Response.Stream<Object> updateUserInfo(@PathVariable Long id, @RequestBody Object userInfo) {
        return new Response.Stream<>().success().setMessage("更新用户信息成功");
    }
}
