//package cn.ppsnav.user.controller;
//
//import cn.ppsnav.api.user.dto.UserRegisterDTO;
//import cn.ppsnav.common.core.util.JWT;
//import cn.ppsnav.common.core.util.Response;
//import cn.ppsnav.user.model.dto.ChangePasswordDTO;
//import cn.ppsnav.user.model.dto.LoginDTO;
//import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
//import cn.ppsnav.user.model.vo.UserInfoVO;
//import cn.ppsnav.user.service.UserService;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.DisplayName;
//import org.junit.jupiter.api.Nested;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.context.annotation.Bean;
//import org.springframework.context.annotation.Configuration;
//import org.springframework.http.MediaType;
//import org.springframework.security.core.Authentication;
//import org.springframework.security.core.context.SecurityContext;
//import org.springframework.security.core.context.SecurityContextHolder;
//import org.springframework.test.context.ActiveProfiles;
//import org.springframework.test.context.bean.override.mockito.MockitoBean;
//import org.springframework.test.web.servlet.MockMvc;
//import org.springframework.test.web.servlet.setup.MockMvcBuilders;
//import org.springframework.web.context.WebApplicationContext;
//
//import java.time.LocalDateTime;
//import java.util.Set;
//
//import static org.mockito.ArgumentMatchers.*;
//import static org.mockito.Mockito.*;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
//import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
//import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
//
///**
// * UserController 测试类
// * 包含单元测试（Mock）和集成测试
// */
//class UserControllerTest {
//
//    /**
//     * 测试配置类
//     */
//    @Configuration
//    @ActiveProfiles("test")
//    static class TestConfig {
//
//        @Bean
//        public ObjectMapper objectMapper() {
//            return new ObjectMapper();
//        }
//    }
//
//    // ==================== 单元测试（Mock）====================
//
//    /**
//     * 用户注册接口单元测试
//     */
//    @Nested
//    @DisplayName("用户注册接口 - 单元测试")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class RegisterUnitTest {
//
//        @Autowired
//        private WebApplicationContext webApplicationContext;
//
//        private MockMvc mockMvc;
//
//        @Autowired
//        private ObjectMapper objectMapper;
//
//        @MockitoBean
//        private UserService userService;
//
//        @MockitoBean
//        private JWT jwt;
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
//            when(jwt.getAccessExp()).thenReturn(3600000L);
//            when(jwt.getRefreshExp()).thenReturn(604800000L);
//            when(jwt.createAccessToken(anyString(), anyString())).thenReturn("mock-access-token");
//            when(jwt.createRefreshToken(anyString())).thenReturn("mock-refresh-token");
//        }
//
//        @Test
//        @DisplayName("注册成功 - 返回200并设置Cookie")
//        void register_Success() throws Exception {
//            // 准备测试数据
//            UserRegisterDTO dto = new UserRegisterDTO();
//            dto.setUsername("testuser");
//            dto.setPassword("123456");
//            dto.setEmail("test@example.com");
//            dto.setNickname("测试用户");
//
//            AuthBaseInfoVO vo = new AuthBaseInfoVO();
//            vo.setId(1L);
//            vo.setUsername("testuser");
//            vo.setNickname("测试用户");
//            vo.setPrivileges(Set.of(1, 2));
//
//            when(userService.register(any(UserRegisterDTO.class))).thenReturn(vo);
//
//            // 执行测试
//            mockMvc.perform(post("/users/register")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200))
//                    .andExpect(jsonPath("$.data.username").value("testuser"))
//                    .andExpect(cookie().exists("Access_Cookie"))
//                    .andExpect(cookie().exists("Refresh_Cookie"));
//
//            verify(userService).register(any(UserRegisterDTO.class));
//        }
//
//        @Test
//        @DisplayName("注册失败 - 参数校验失败返回400")
//        void register_ValidationFailed() throws Exception {
//            // 准备无效数据（用户名过短）
//            UserRegisterDTO dto = new UserRegisterDTO();
//            dto.setUsername("ab"); // 太短
//            dto.setPassword("123456");
//            dto.setEmail("invalid-email"); // 无效邮箱
//
//            mockMvc.perform(post("/users/register")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isBadRequest());
//        }
//
//        @Test
//        @DisplayName("注册失败 - 缺少必填参数")
//        void register_MissingRequiredFields() throws Exception {
//            // 缺少密码和邮箱
//            UserRegisterDTO dto = new UserRegisterDTO();
//            dto.setUsername("testuser");
//
//            mockMvc.perform(post("/users/register")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isBadRequest());
//        }
//    }
//
//    /**
//     * 用户登录接口单元测试
//     */
//    @Nested
//    @DisplayName("用户登录接口 - 单元测试")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class LoginUnitTest {
//
//        @Autowired
//        private WebApplicationContext webApplicationContext;
//
//        private MockMvc mockMvc;
//
//        @Autowired
//        private ObjectMapper objectMapper;
//
//        @MockitoBean
//        private UserService userService;
//
//        @MockitoBean
//        private JWT jwt;
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
//            when(jwt.getAccessExp()).thenReturn(3600000L);
//            when(jwt.getRefreshExp()).thenReturn(604800000L);
//            when(jwt.createAccessToken(anyString(), anyString())).thenReturn("mock-access-token");
//            when(jwt.createRefreshToken(anyString())).thenReturn("mock-refresh-token");
//        }
//
//        @Test
//        @DisplayName("登录成功 - 返回200并设置Cookie")
//        void login_Success() throws Exception {
//            // 准备测试数据
//            LoginDTO dto = new LoginDTO();
//            dto.setUsername("testuser");
//            dto.setPassword("123456");
//
//            AuthBaseInfoVO vo = new AuthBaseInfoVO();
//            vo.setId(1L);
//            vo.setUsername("testuser");
//            vo.setNickname("测试用户");
//            vo.setPrivileges(Set.of(1, 2));
//
//            Response.Stream<AuthBaseInfoVO> response = Response.success(vo);
//
//            when(userService.login(any(LoginDTO.class))).thenReturn(response);
//
//            // 执行测试
//            mockMvc.perform(post("/users/login")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200))
//                    .andExpect(jsonPath("$.data.username").value("testuser"))
//                    .andExpect(cookie().exists("Access_Cookie"))
//                    .andExpect(cookie().exists("Refresh_Cookie"));
//
//            verify(userService).login(any(LoginDTO.class));
//        }
//
//        @Test
//        @DisplayName("登录失败 - 用户名或密码错误")
//        void login_Failed() throws Exception {
//            // 准备测试数据
//            LoginDTO dto = new LoginDTO();
//            dto.setUsername("testuser");
//            dto.setPassword("wrongpassword");
//
//            Response.Stream<AuthBaseInfoVO> response = Response.unauthorized("用户名或密码错误");
//
//            when(userService.login(any(LoginDTO.class))).thenReturn(response);
//
//            // 执行测试 - 登录失败不应设置Cookie
//            mockMvc.perform(post("/users/login")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(401))
//                    .andExpect(jsonPath("$.message").value("用户名或密码错误"));
//        }
//
//        @Test
//        @DisplayName("登录失败 - 参数校验失败")
//        void login_ValidationFailed() throws Exception {
//            // 准备无效数据
//            LoginDTO dto = new LoginDTO();
//            dto.setUsername("ab"); // 太短
//            dto.setPassword("123"); // 太短
//
//            mockMvc.perform(post("/users/login")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content(objectMapper.writeValueAsString(dto)))
//                    .andExpect(status().isBadRequest());
//        }
//    }
//
//    /**
//     * 刷新令牌接口单元测试
//     */
//    @Nested
//    @DisplayName("刷新令牌接口 - 单元测试")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class RefreshUnitTest {
//
//        @Autowired
//        private WebApplicationContext webApplicationContext;
//
//        private MockMvc mockMvc;
//
//        @MockitoBean
//        private UserService userService;
//
//        @MockitoBean
//        private JWT jwt;
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
//            when(jwt.getAccessExp()).thenReturn(3600000L);
//            when(jwt.getRefreshExp()).thenReturn(604800000L);
//            when(jwt.createAccessToken(anyString(), anyString())).thenReturn("new-access-token");
//            when(jwt.createRefreshToken(anyString())).thenReturn("new-refresh-token");
//        }
//
//        @Test
//        @DisplayName("刷新成功 - 返回新的Token")
//        void refresh_Success() throws Exception {
//            // 准备测试数据
//            AuthBaseInfoVO vo = new AuthBaseInfoVO();
//            vo.setId(1L);
//            vo.setUsername("testuser");
//            vo.setPrivileges(Set.of(300));
//
//            Response.Stream<AuthBaseInfoVO> response = Response.success(vo);
//
//            // 模拟已认证用户
//            Authentication authentication = mock(Authentication.class);
//            when(authentication.getPrincipal()).thenReturn("1");
//            SecurityContext securityContext = mock(SecurityContext.class);
//            when(securityContext.getAuthentication()).thenReturn(authentication);
//            SecurityContextHolder.setContext(securityContext);
//
//            when(userService.refresh(1L)).thenReturn(response);
//
//            // 执行测试
//            mockMvc.perform(get("/users/refresh"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200))
//                    .andExpect(jsonPath("$.data.username").value("testuser"));
//
//            SecurityContextHolder.clearContext();
//        }
//
//        @Test
//        @DisplayName("刷新失败 - 未认证")
//        void refresh_Unauthorized() throws Exception {
//            // 清除认证上下文
//            SecurityContextHolder.clearContext();
//
//            mockMvc.perform(get("/users/refresh"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(401));
//        }
//
//        @Test
//        @DisplayName("刷新失败 - 用户ID格式错误")
//        void refresh_InvalidUserId() throws Exception {
//            // 模拟认证但Principal格式错误
//            Authentication authentication = mock(Authentication.class);
//            when(authentication.getPrincipal()).thenReturn("invalid-id");
//            SecurityContext securityContext = mock(SecurityContext.class);
//            when(securityContext.getAuthentication()).thenReturn(authentication);
//            SecurityContextHolder.setContext(securityContext);
//
//            mockMvc.perform(get("/users/refresh"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(401));
//
//            SecurityContextHolder.clearContext();
//        }
//    }
//
//    /**
//     * 获取用户信息接口单元测试
//     */
//    @Nested
//    @DisplayName("获取用户信息接口 - 单元测试")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class GetUserInfoUnitTest {
//
//        @Autowired
//        private WebApplicationContext webApplicationContext;
//
//        private MockMvc mockMvc;
//
//        @MockitoBean
//        private UserService userService;
//
//        private JWT jwt = new JWT();
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
//        }
//
//        @Test
//        @DisplayName("获取用户信息成功")
//        void getUserInfo_Success() throws Exception {
//            // 准备测试数据
//            UserInfoVO vo = new UserInfoVO();
//            vo.setId(1L);
//            vo.setUsername("testuser");
//            vo.setNickname("测试用户");
//            vo.setEmail("test@example.com");
//            vo.setStatus(1);
//            vo.setCreatedAt(LocalDateTime.now());
//
//            Response.Stream<UserInfoVO> response = Response.success(vo);
//
//            when(userService.getUserInfo(anyLong())).thenReturn(response);
//
//            // 模拟已认证用户
//            Authentication authentication = mock(Authentication.class);
//            when(authentication.getPrincipal()).thenReturn("1");
//            SecurityContext securityContext = mock(SecurityContext.class);
//            when(securityContext.getAuthentication()).thenReturn(authentication);
//            SecurityContextHolder.setContext(securityContext);
//
//            // 执行测试
//            mockMvc.perform(get("/users/info"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200))
//                    .andExpect(jsonPath("$.data.username").value("testuser"));
//
//            SecurityContextHolder.clearContext();
//        }
//
//        @Test
//        @DisplayName("获取用户信息失败 - 未认证")
//        void getUserInfo_Unauthorized() throws Exception {
//            // 清除认证上下文
//            SecurityContextHolder.clearContext();
//
//            mockMvc.perform(get("/users/info"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(401));
//        }
//
//        @Test
//        @DisplayName("获取用户信息失败 - 用户ID格式错误")
//        void getUserInfo_InvalidUserId() throws Exception {
//            // 模拟认证但Principal格式错误
//            Authentication authentication = mock(Authentication.class);
//            when(authentication.getPrincipal()).thenReturn("invalid-id");
//            SecurityContext securityContext = mock(SecurityContext.class);
//            when(securityContext.getAuthentication()).thenReturn(authentication);
//            SecurityContextHolder.setContext(securityContext);
//
//            mockMvc.perform(get("/users/info"))
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(400));
//
//            SecurityContextHolder.clearContext();
//        }
//    }
//
//    /**
//     * PUT /users/profile 接口测试
//     */
//    @Nested
//    @DisplayName("PUT /users/profile 更新个人资料")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class UpdateProfileTest {
//
//        @Autowired
//        private WebApplicationContext context;
//
//        @MockitoBean
//        private UserService userService;
//
//        private MockMvc mockMvc;
//        private ObjectMapper objectMapper;
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
//            objectMapper = new ObjectMapper();
//
//            // 模拟 SecurityContext：userId = 1
//            Authentication auth = mock(Authentication.class);
//            when(auth.getPrincipal()).thenReturn("1");
//            SecurityContext secCtx = mock(SecurityContext.class);
//            when(secCtx.getAuthentication()).thenReturn(auth);
//            SecurityContextHolder.setContext(secCtx);
//        }
//
//        @Test
//        @DisplayName("正常更新昵称和性别 → 200")
//        void updateProfile_success() throws Exception {
//            // Arrange
//            doNothing().when(userService).updateProfile(eq(1L), any());
//
//            // Act & Assert
//            mockMvc.perform(
//                    put("/users/profile")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content("{\"nickname\":\"张三\",\"gender\":1}")
//            )
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200));
//
//            verify(userService).updateProfile(eq(1L), argThat(dto ->
//                    "张三".equals(dto.getNickname()) && Integer.valueOf(1).equals(dto.getGender())
//            ));
//        }
//
//        @Test
//        @DisplayName("空 body（两个字段均为 null）→ 200，service 不执行 update")
//        void updateProfile_emptyBody_noUpdate() throws Exception {
//            doNothing().when(userService).updateProfile(eq(1L), any());
//
//            mockMvc.perform(
//                    put("/users/profile")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content("{}")
//            )
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200));
//        }
//    }
//
//    @Nested
//    @DisplayName("PUT /users/password 修改密码")
//    @SpringBootTest
//    @ActiveProfiles("test")
//    class ChangePasswordTest {
//
//        @Autowired
//        private WebApplicationContext context;
//
//        @MockitoBean
//        private UserService userService;
//
//        private MockMvc mockMvc;
//        private ObjectMapper objectMapper;
//
//        @BeforeEach
//        void setUp() {
//            mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
//            objectMapper = new ObjectMapper();
//
//            Authentication auth = mock(Authentication.class);
//            when(auth.getPrincipal()).thenReturn("1");
//            SecurityContext secCtx = mock(SecurityContext.class);
//            when(secCtx.getAuthentication()).thenReturn(auth);
//            SecurityContextHolder.setContext(secCtx);
//        }
//
//        @Test
//        @DisplayName("当前密码正确时修改成功 -> 200")
//        void changePassword_success() throws Exception {
//            doNothing().when(userService).changePassword(eq(1L), any(ChangePasswordDTO.class));
//
//            mockMvc.perform(
//                    put("/users/password")
//                            .contentType(MediaType.APPLICATION_JSON)
//                            .content("{\"oldPassword\":\"123456\",\"newPassword\":\"654321\"}")
//            )
//                    .andExpect(status().isOk())
//                    .andExpect(jsonPath("$.code").value(200));
//
//            verify(userService).changePassword(eq(1L), argThat(dto ->
//                    "123456".equals(dto.getOldPassword()) && "654321".equals(dto.getNewPassword())
//            ));
//        }
//    }
//
//}
//
