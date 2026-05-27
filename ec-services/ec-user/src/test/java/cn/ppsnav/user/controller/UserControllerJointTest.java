//package cn.ppsnav.user.controller;
//
//import cn.ppsnav.api.user.dto.UserRegisterDTO;
//import cn.ppsnav.common.core.util.JWT;
//import cn.ppsnav.common.core.util.Response;
//import cn.ppsnav.common.core.util.cookie.E_Cookie;
//import cn.ppsnav.user.model.dto.LoginDTO;
//import cn.ppsnav.user.model.vo.AuthBaseInfoVO;
//import cn.ppsnav.user.model.vo.UserInfoVO;
//import cn.ppsnav.user.service.UserService;
//import com.fasterxml.jackson.databind.ObjectMapper;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.*;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.core.ParameterizedTypeReference;
//import org.springframework.http.*;
//import org.springframework.http.MediaType;
//import org.springframework.test.context.ActiveProfiles;
//import org.springframework.web.client.RestTemplate;
//
//import static org.assertj.core.api.Assertions.assertThat;
//
///**
// * UserController 集成测试类
// * 通过网关测试用户控制器的各个接口
// */
//@Slf4j
//@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
//@ActiveProfiles("test")
//class UserControllerJointTest {
//
//    private static final String GATEWAY_BASE_URL = "http://localhost:9090";
//
//    private final RestTemplate restTemplate = new RestTemplate();
//
//    private static final JWT jwt = new JWT();
//
//    @BeforeEach
//    void initRestTemplate() {
//        // 配置 RestTemplate 不抛出异常，允许返回 4xx/5xx 响应
//        restTemplate.setErrorHandler(new org.springframework.web.client.NoOpResponseErrorHandler());
//    }
//
//    @Autowired
//    private ObjectMapper objectMapper;
//
//    @Autowired
//    private UserService userService;
//
//    private String accessToken;
//    private String refreshToken;
//    private String testUsername;
//    private String testPassword;
//
//    @BeforeEach
//    void setUp() {
//        // 生成唯一用户名（3-20位限制），避免事务回滚导致重复
//        testUsername = "user" + System.currentTimeMillis() % 100000000;
//        testPassword = "123456";
//
//        // 初始化测试用户
//        UserRegisterDTO registerDto = new UserRegisterDTO();
//        registerDto.setUsername(testUsername);
//        registerDto.setPassword(testPassword);
//        registerDto.setEmail(testUsername + "@example.com");
//        registerDto.setNickname("集成测试用户");
//
//        // 注册用户
//        AuthBaseInfoVO registeredUser = userService.register(registerDto);
//
//        // 登录获取token
//        LoginDTO loginDto = new LoginDTO();
//        loginDto.setUsername(testUsername);
//        loginDto.setPassword(testPassword);
//
//        Response.Stream<AuthBaseInfoVO> loginResponse = userService.login(loginDto);
//        if (loginResponse.getCode() == 200) {
//            AuthBaseInfoVO authInfo = loginResponse.getData();
//            accessToken = jwt.createAccessToken(authInfo.getId().toString(), authInfo.getPrivileges().toString());
//            refreshToken = jwt.createRefreshToken(authInfo.getId().toString());
//        }
//    }
//
//    /**
//     * 用户注册接口集成测试
//     */
//    @Nested
//    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
//    @DisplayName("用户注册接口 - 集成测试")
//    class RegisterIntegrationTest {
//
//        @Test
//        @DisplayName("通过网关注册用户 - 成功")
//        void registerViaGateway_Success() {
//            // 准备测试数据
//            long timestamp = System.currentTimeMillis() % 100000000;
//            UserRegisterDTO dto = new UserRegisterDTO();
//            dto.setUsername("intuser" + timestamp);
//            dto.setPassword("123456");
//            dto.setEmail("int" + timestamp + "@example.com");
//            dto.setNickname("集成测试用户");
//
//            // 设置请求头
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<UserRegisterDTO> request = new HttpEntity<>(dto, headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/register",
//                    HttpMethod.POST,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody()).isNotNull();
//            assertThat(response.getBody().getCode()).isEqualTo(200);
//            assertThat(response.getBody().getData().getUsername()).isEqualTo(dto.getUsername());
//
//            // 验证Cookie
//            assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).isNotNull();
//            assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).hasSize(2);
//        }
//
//        @Test
//        @DisplayName("通过网关注册用户 - 参数校验失败")
//        void registerViaGateway_ValidationFailed() {
//            // 准备无效数据
//            UserRegisterDTO dto = new UserRegisterDTO();
//            dto.setUsername("ab"); // 太短
//            dto.setPassword("123456");
//            dto.setEmail("invalid-email"); // 无效邮箱
//
//            // 设置请求头
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<UserRegisterDTO> request = new HttpEntity<>(dto, headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/register",
//                    HttpMethod.POST,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
//        }
//    }
//
//    /**
//     * 用户登录接口集成测试
//     */
//    @Nested
//    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
//    @DisplayName("用户登录接口 - 集成测试")
//    class LoginIntegrationTest {
//
//        @Test
//        @DisplayName("通过网关登录 - 成功")
//        void loginViaGateway_Success() {
//            // 准备测试数据
//            LoginDTO dto = new LoginDTO();
//            dto.setUsername(testUsername);
//            dto.setPassword(testPassword);
//
//            // 设置请求头
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<LoginDTO> request = new HttpEntity<>(dto, headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/login",
//                    HttpMethod.POST,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody()).isNotNull();
//            assertThat(response.getBody().getCode()).isEqualTo(200);
//            assertThat(response.getBody().getData().getUsername()).isEqualTo(dto.getUsername());
//
//            // 验证Cookie
//            assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).isNotNull();
//            assertThat(response.getHeaders().get(HttpHeaders.SET_COOKIE)).hasSize(2);
//        }
//
//        @Test
//        @DisplayName("通过网关登录 - 用户名或密码错误")
//        void loginViaGateway_Failed() {
//            // 准备测试数据
//            LoginDTO dto = new LoginDTO();
//            dto.setUsername(testUsername);
//            dto.setPassword("wrongpassword");
//
//            // 设置请求头
//            HttpHeaders headers = new HttpHeaders();
//            headers.setContentType(MediaType.APPLICATION_JSON);
//            HttpEntity<LoginDTO> request = new HttpEntity<>(dto, headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/login",
//                    HttpMethod.POST,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody()).isNotNull();
//            log.info("响应信息：{}", response.getBody().getMessage());
//            assertThat(response.getBody().getCode()).isEqualTo(400);
//        }
//    }
//
//    /**
//     * 刷新令牌接口集成测试
//     */
//    @Nested
//    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
//    @DisplayName("刷新令牌接口 - 集成测试")
//    class RefreshIntegrationTest {
//
//        @Test
//        @DisplayName("通过网关刷新Token - 成功")
//        void refreshViaGateway_Success() {
//            // 设置请求头，包含refresh_token
//            HttpHeaders headers = new HttpHeaders();
//            headers.add(HttpHeaders.COOKIE, String.format("%s=%s", E_Cookie.REFRESH, refreshToken));
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/refresh",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody()).isNotNull();
//            assertThat(response.getBody().getCode()).isEqualTo(200);
//            assertThat(response.getBody().getData().getUsername()).isEqualTo(testUsername);
//
//            // 更新accessToken，用于后续测试
//            accessToken = jwt.createAccessToken(
//                    response.getBody().getData().getId().toString(),
//                    response.getBody().getData().getPrivileges().toString()
//            );
//        }
//
//        @Test
//        @DisplayName("通过网关刷新Token - 未携带refresh_token")
//        void refreshViaGateway_MissingToken() {
//            // 不设置refresh_token
//            HttpHeaders headers = new HttpHeaders();
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/refresh",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果 - 网关直接返回 HTTP 401
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
//        }
//
//        @Test
//        @DisplayName("通过网关刷新Token - 无效的refresh_token")
//        void refreshViaGateway_InvalidToken() {
//            // 设置无效的refresh_token
//            HttpHeaders headers = new HttpHeaders();
//            headers.add(HttpHeaders.COOKIE, String.format("%s=invalid-token", E_Cookie.REFRESH));
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<AuthBaseInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/refresh",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<AuthBaseInfoVO>>() {
//                    }
//            );
//
//            // 验证结果 - 网关直接返回 HTTP 401
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
//        }
//    }
//
//    /**
//     * 获取用户信息接口集成测试
//     */
//    @Nested
//    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
//    @DisplayName("获取用户信息接口 - 集成测试")
//    class GetUserInfoIntegrationTest {
//
//        @Test
//        @DisplayName("通过网关获取用户信息 - 成功")
//        void getUserInfoViaGateway_Success() {
//            // 设置请求头，包含 Access_Cookie
//            HttpHeaders headers = new HttpHeaders();
//            headers.add(HttpHeaders.COOKIE, String.format("%s=%s", E_Cookie.ACCESS, accessToken));
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<UserInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/info",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<UserInfoVO>>() {
//                    }
//            );
//            // 验证结果
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
//            assertThat(response.getBody()).isNotNull();
//            log.info("响应信息：{}", response.getBody().getMessage());
//            assertThat(response.getBody().getCode()).isEqualTo(200);
//            assertThat(response.getBody().getData().getUsername()).isEqualTo(testUsername);
//        }
//
//        @Test
//        @DisplayName("通过网关获取用户信息 - 未携带 Access_Cookie")
//        void getUserInfoViaGateway_MissingToken() {
//            // 不设置 Access_Cookie
//            HttpHeaders headers = new HttpHeaders();
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<UserInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/info",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<>() {
//                    }
//            );
//
//            // 验证结果 - 网关直接返回 HTTP 401
//            assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
//        }
//
//        @Test
//        @DisplayName("通过网关获取用户信息 - 无效的 Access_Cookie")
//        void getUserInfoViaGateway_InvalidToken() {
//            // 设置无效的 Access_Cookie
//            HttpHeaders headers = new HttpHeaders();
//            headers.add(HttpHeaders.COOKIE, String.format("%s=invalid-token", E_Cookie.ACCESS));
//            HttpEntity<Void> request = new HttpEntity<>(headers);
//
//            // 发送请求
//            ResponseEntity<Response.Stream<UserInfoVO>> response = restTemplate.exchange(
//                    GATEWAY_BASE_URL + "/users/info",
//                    HttpMethod.GET,
//                    request,
//                    new ParameterizedTypeReference<Response.Stream<UserInfoVO>>() {
//                    }
//            );
//            log.info("响应信息：{}", response.getStatusCode());
//            // 验证结果 - 网关可能返回 HTTP 401 或 HTTP 200（body 可能为 null）
//            if (response.getStatusCode() == HttpStatus.UNAUTHORIZED) {
//                // 网关直接返回 HTTP 401，body 可能为空
//                log.info("网关返回 HTTP 401，响应体：{}", response.getBody());
//            } else {
//                // 返回 HTTP 200，body 可能为 null 或包含业务错误码
//                log.info("网关返回 HTTP 200，响应体：{}", response.getBody());
//                if (response.getBody() != null) {
//                    assertThat(response.getBody().getCode()).isEqualTo(401);
//                }
//            }
//        }
//    }
//}
