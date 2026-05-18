package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.Provider.model.dto.User.RegisterDTO;
import cn.ppsnav.Provider.model.vo.UserBaseInfoVO;
import cn.ppsnav.Provider.service.UserService;
import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.os.net.security.jwt.JWT;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@Slf4j
@DisplayName("用户认证控制器测试")
class UserAuthControllerTest {

    private UserService userService;
    private Cookie cookie;
    private JWT jwt;
    private UserAuthController userAuthController;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        cookie = mock(Cookie.class);
        jwt = mock(JWT.class);
        userAuthController = new UserAuthController(cookie, jwt, userService);
    }

    @Nested
    @DisplayName("注册功能测试")
    class register {

        @Test
        @DisplayName("成功注册 - 正常流程")
        void register_Success() {
            // 准备测试数据
            RegisterDTO registerDTO = new RegisterDTO().setUsername("testuser").setPassword("Abc@123456").setEmail("test@example.com").setNickname("测试用户");

            UserBaseInfoVO expectedVO = new UserBaseInfoVO().setId(1L).setUsername("testuser").setNickname("测试用户");

            // 模拟依赖行为
            when(userService.register(any(RegisterDTO.class))).thenReturn(expectedVO);
            when(jwt.createAccessToken(any(String.class), any())).thenReturn("mock_token");
            when(cookie.withResponse(any(HttpServletResponse.class))).thenReturn(cookie);
            when(cookie.setValue(any(String.class))).thenReturn(cookie);

            MockHttpServletResponse response = new MockHttpServletResponse();

            // 执行测试
            Response.Stream<Object> result = userAuthController.register(response, registerDTO);
            log.info("测试结果：{}", result);

            // 验证结果
            assertNotNull(result);
            assertTrue(result.checkSuccess());
            assertEquals("注册成功", result.getMessage());
            assertNotNull(result.getData());

            UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();
            assertEquals(1L, actualVO.getId());
            assertEquals("testuser", actualVO.getUsername());
            assertEquals("测试用户", actualVO.getNickname());

            // 验证方法调用
            verify(userService, times(1)).register(registerDTO);
            verify(cookie, times(2)).withResponse(response);
            verify(cookie, times(2)).setValue("mock_token");
        }

        @Test
        @DisplayName("注册失败 - 用户名已存在")
        void register_UsernameAlreadyExists() {
            RegisterDTO registerDTO = new RegisterDTO().setUsername("existinguser").setPassword("Abc@123456").setEmail("test@example.com");

            when(userService.register(any(RegisterDTO.class))).thenThrow(new RuntimeException("用户名已存在"));

            MockHttpServletResponse response = new MockHttpServletResponse();

            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            assertNotNull(result);
            assertFalse(result.checkSuccess());
            assertEquals("用户名已存在", result.getMessage());
            assertTrue(result.checkEmptyData());

            verify(userService, times(1)).register(registerDTO);
            verify(cookie, never()).withResponse(any());
        }

        @Test
        @DisplayName("注册失败 - 邮箱已被注册")
        void register_EmailAlreadyExists() {
            RegisterDTO registerDTO = new RegisterDTO();
            registerDTO.setUsername("newuser");
            registerDTO.setPassword("Abc@123456");
            registerDTO.setEmail("existing@example.com");

            when(userService.register(any(RegisterDTO.class))).thenThrow(new RuntimeException("邮箱已被注册"));

            MockHttpServletResponse response = new MockHttpServletResponse();

            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            assertNotNull(result);
            assertFalse(result.checkSuccess());
            assertEquals("邮箱已被注册", result.getMessage());

            verify(userService, times(1)).register(registerDTO);
        }

        @Test
        @DisplayName("注册失败 - 系统异常")
        void register_SystemException() {
            RegisterDTO registerDTO = new RegisterDTO();
            registerDTO.setUsername("testuser");
            registerDTO.setPassword("Abc@123456");
            registerDTO.setEmail("test@example.com");

            when(userService.register(any(RegisterDTO.class))).thenThrow(new RuntimeException("数据库连接失败"));

            MockHttpServletResponse response = new MockHttpServletResponse();

            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            assertNotNull(result);
            assertFalse(result.checkSuccess());
            assertEquals("数据库连接失败", result.getMessage());

            verify(userService, times(1)).register(registerDTO);
        }

        @Test
        @DisplayName("注册成功 - 验证双令牌设置")
        void register_VerifyDoubleTokenSetting() {
            RegisterDTO registerDTO = new RegisterDTO().setUsername("testuser").setPassword("Abc@123456").setEmail("test@example.com");

            UserBaseInfoVO expectedVO = new UserBaseInfoVO().setId(99L).setUsername("testuser").setNickname("testuser");

            when(userService.register(any(RegisterDTO.class))).thenReturn(expectedVO);
            when(jwt.createAccessToken(eq("99"), isNull())).thenReturn("access_token", "refresh_token");
            when(cookie.withResponse(any(HttpServletResponse.class))).thenReturn(cookie);
            when(cookie.setValue(any(String.class))).thenReturn(cookie);

            MockHttpServletResponse response = new MockHttpServletResponse();

            userAuthController.register(response, registerDTO);

            ArgumentCaptor<String> tokenCaptor = ArgumentCaptor.forClass(String.class);
            verify(cookie, times(2)).setValue(tokenCaptor.capture());

            assertEquals(2, tokenCaptor.getAllValues().size());
        }

        @Nested
        @DisplayName("注册参数验证")
        class RegisterValidationTests {

            @Test
            @DisplayName("注册成功 - 昵称为空时使用用户名")
            void register_NicknameIsNull_UseUsername() {
                RegisterDTO registerDTO = new RegisterDTO().setUsername("testuser").setPassword("Abc@123456").setEmail("test@example.com");
                // nickname 为 null

                UserBaseInfoVO expectedVO = new UserBaseInfoVO().setId(1L).setUsername("testuser").setNickname("testuser"); // 应该使用 username

                when(userService.register(any(RegisterDTO.class))).thenReturn(expectedVO);
                when(jwt.createAccessToken(any(String.class), any())).thenReturn("mock_token");
                when(cookie.withResponse(any(HttpServletResponse.class))).thenReturn(cookie);
                when(cookie.setValue(any(String.class))).thenReturn(cookie);

                MockHttpServletResponse response = new MockHttpServletResponse();

                Response.Stream<Object> result = userAuthController.register(response, registerDTO);

                assertTrue(result.checkSuccess());
                UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();
                assertEquals("testuser", actualVO.getNickname());
            }
        }
    }

    @Nested
    @DisplayName("登录功能测试")
    class login {

        @Test
        @DisplayName("登录成功")
        void login_Success() {
            when(jwt.createAccessToken(any(String.class), any())).thenReturn("mock_token");
            when(cookie.withResponse(any(HttpServletResponse.class))).thenReturn(cookie);
            when(cookie.setValue(any(String.class))).thenReturn(cookie);

            MockHttpServletResponse response = new MockHttpServletResponse();

            Response.Stream<Object> result = userAuthController.login(response);

            assertNotNull(result);
            assertTrue(result.checkSuccess());
            assertEquals("登录成功", result.getMessage());

            verify(cookie, times(2)).withResponse(response);
            verify(cookie, times(2)).setValue("mock_token");
        }
    }

    @Nested
    @DisplayName("刷新令牌功能测试")
    class refreshCookie {

        @Test
        @DisplayName("刷新令牌成功")
        void refreshCookie_Success() {
            when(jwt.createAccessToken(any(String.class), any())).thenReturn("mock_token");
            when(cookie.withResponse(any(HttpServletResponse.class))).thenReturn(cookie);
            when(cookie.setValue(any(String.class))).thenReturn(cookie);

            MockHttpServletResponse response = new MockHttpServletResponse();

            Response.Stream<Object> result = userAuthController.refreshCookie(response);

            assertNotNull(result);
            assertTrue(result.checkSuccess());
            assertEquals("刷新成功", result.getMessage());

            verify(cookie, times(2)).withResponse(response);
            verify(cookie, times(2)).setValue("mock_token");
        }
    }
}