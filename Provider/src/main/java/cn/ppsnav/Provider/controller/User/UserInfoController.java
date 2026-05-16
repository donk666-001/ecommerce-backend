package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.os.net.security.jwt.JWT;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/user/info")
@Tag(name = "用户-信息管理", description = "用户信息的增删改查")
public class UserInfoController {

    private final JWT jwt;

    public UserInfoController(JWT jwt) {
        this.jwt = jwt;
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取用户信息", description = "根据ID获取用户详细信息", tags = {"信息管理"})
    public Response.Stream<Object> getUserInfo(HttpServletRequest request, @PathVariable Long id) {
        String userId = jwt.getUserIdFromAuthentication();
        List<Integer> privileges = jwt.getPrivilegesFromAuthentication();
        log.info("用户ID：{}", userId);
        privileges.stream().map(item -> "用户权限：" + item).forEach(log::info);
        return new Response.Stream<>().success().setMessage("获取用户信息成功");
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新用户信息", description = "更新用户详细信息", tags = {"信息管理"})
    public Response.Stream<Object> updateUserInfo(@PathVariable Long id, @RequestBody Object userInfo) {
        return new Response.Stream<>().success().setMessage("更新用户信息成功");
    }
}
