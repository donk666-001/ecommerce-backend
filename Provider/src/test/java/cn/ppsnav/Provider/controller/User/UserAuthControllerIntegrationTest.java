package cn.ppsnav.Provider.controller.User;

import cn.ppsnav.Provider.model.dto.User.RegisterDTO;
import cn.ppsnav.Provider.model.entity.User;
import cn.ppsnav.Provider.model.vo.UserBaseInfoVO;
import cn.ppsnav.Provider.repository.User.UserMapper;
import cn.ppsnav.Provider.service.UserService;
import cn.ppsnav.backend.transport.Response;
import cn.ppsnav.os.net.security.cookie.Cookie;
import cn.ppsnav.os.net.security.jwt.JWT;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 用户认证控制器集成测试
 * 使用真实数据库和完整的 Spring 上下文
 */
@SpringBootTest
@Transactional // 每个测试方法执行后自动回滚，保持数据库干净
@DisplayName("用户认证控制器集成测试")
class UserAuthControllerIntegrationTest {

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private Cookie cookie;

    @Autowired
    private JWT jwt;

    private UserAuthController userAuthController;

    @BeforeEach
    void setUp() {
        userAuthController = new UserAuthController(cookie, jwt, userService);
    }

    @AfterEach
    void tearDown() {
        // 清理测试数据（虽然 @Transactional 会自动回滚，但这里可以做一些额外清理）
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(User::getUsername, "test_");
        userMapper.delete(wrapper);
    }

    @Nested
    @DisplayName("注册功能集成测试")
    class RegisterIntegrationTests {

        @Test
        @DisplayName("成功注册 - 验证数据写入数据库")
        void register_Success_ShouldInsertIntoDatabase() {
            // 准备测试数据
            RegisterDTO registerDTO = new RegisterDTO()
                    .setUsername("test_integration_user")
                    .setPassword("Abc@123456")
                    .setEmail("test_integration@example.com")
                    .setNickname("集成测试用户");

            MockHttpServletResponse response = new MockHttpServletResponse();

            // 执行注册
            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            // 验证响应
            assertNotNull(result);
            assertTrue(result.isSuccess());
            assertEquals("注册成功", result.getMessage());
            assertNotNull(result.getData());

            UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();
            assertNotNull(actualVO.getId());
            assertEquals("test_integration_user", actualVO.getUsername());
            assertEquals("集成测试用户", actualVO.getNickname());

            // 验证数据库中确实有数据
            User savedUser = userMapper.selectById(actualVO.getId());
            assertNotNull(savedUser);
            assertEquals("test_integration_user", savedUser.getUsername());
            assertEquals("test_integration@example.com", savedUser.getEmail());
            assertEquals("集成测试用户", savedUser.getNickname());
            assertEquals(1, savedUser.getStatus()); // 默认状态为正常
            assertNotNull(savedUser.getPassword()); // 密码应该已加密
            assertNotEquals("Abc@123456", savedUser.getPassword()); // 密码不应该是明文
        }

        @Test
        @DisplayName("注册失败 - 用户名已存在")
        void register_UsernameAlreadyExists_ShouldReturnError() {
            // 先创建一个用户
            RegisterDTO firstRegister = new RegisterDTO()
                    .setUsername("test_duplicate_user")
                    .setPassword("Abc@123456")
                    .setEmail("first@example.com")
                    .setNickname("第一个用户");

            MockHttpServletResponse response1 = new MockHttpServletResponse();
            Response.Stream<Object> result1 = userAuthController.register(response1, firstRegister);
            assertTrue(result1.isSuccess());

            // 尝试用相同用户名再次注册
            RegisterDTO duplicateRegister = new RegisterDTO()
                    .setUsername("test_duplicate_user")
                    .setPassword("Different@123")
                    .setEmail("second@example.com")
                    .setNickname("第二个用户");

            MockHttpServletResponse response2 = new MockHttpServletResponse();
            Response.Stream<Object> result2 = userAuthController.register(response2, duplicateRegister);

            // 验证返回错误
            assertNotNull(result2);
            assertFalse(result2.isSuccess());
            assertEquals("用户名已存在", result2.getMessage());
            assertTrue(result2.isEmptyData());

            // 验证数据库中只有一个用户
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, "test_duplicate_user");
            long count = userMapper.selectCount(wrapper);
            assertEquals(1, count);
        }

        @Test
        @DisplayName("注册失败 - 邮箱已被注册")
        void register_EmailAlreadyExists_ShouldReturnError() {
            // 先创建一个用户
            RegisterDTO firstRegister = new RegisterDTO()
                    .setUsername("test_user1")
                    .setPassword("Abc@123456")
                    .setEmail("test_duplicate_email@example.com")
                    .setNickname("用户1");

            MockHttpServletResponse response1 = new MockHttpServletResponse();
            Response.Stream<Object> result1 = userAuthController.register(response1, firstRegister);
            assertTrue(result1.isSuccess());

            // 尝试用相同邮箱再次注册
            RegisterDTO duplicateRegister = new RegisterDTO()
                    .setUsername("test_user2")
                    .setPassword("Different@123")
                    .setEmail("test_duplicate_email@example.com")
                    .setNickname("用户2");

            MockHttpServletResponse response2 = new MockHttpServletResponse();
            Response.Stream<Object> result2 = userAuthController.register(response2, duplicateRegister);

            // 验证返回错误
            assertNotNull(result2);
            assertFalse(result2.isSuccess());
            assertEquals("邮箱已被注册", result2.getMessage());

            // 验证数据库中只有一个用户使用该邮箱
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getEmail, "test_duplicate_email@example.com");
            long count = userMapper.selectCount(wrapper);
            assertEquals(1, count);
        }

        @Test
        @DisplayName("注册成功 - 昵称为空时自动使用用户名")
        void register_NicknameIsNull_ShouldUseUsernameAsNickname() {
            RegisterDTO registerDTO = new RegisterDTO()
                    .setUsername("test_no_nickname")
                    .setPassword("Abc@123456")
                    .setEmail("test_no_nickname@example.com");
            // nickname 为 null

            MockHttpServletResponse response = new MockHttpServletResponse();
            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            // 验证响应
            assertTrue(result.isSuccess());
            UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();
            assertEquals("test_no_nickname", actualVO.getNickname());

            // 验证数据库中的昵称
            User savedUser = userMapper.selectById(actualVO.getId());
            assertEquals("test_no_nickname", savedUser.getNickname());
        }

        @Test
        @DisplayName("注册成功 - 验证密码已加密")
        void register_PasswordShouldBeEncrypted() {
            RegisterDTO registerDTO = new RegisterDTO()
                    .setUsername("test_password_encrypt")
                    .setPassword("MySecure@123")
                    .setEmail("test_encrypt@example.com")
                    .setNickname("加密测试");

            MockHttpServletResponse response = new MockHttpServletResponse();
            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            assertTrue(result.isSuccess());
            UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();

            // 从数据库查询用户
            User savedUser = userMapper.selectById(actualVO.getId());
            
            // 验证密码已加密（BCrypt 加密后的密码以 $2a$、$2b$ 或 $2y$ 开头）
            assertTrue(savedUser.getPassword().startsWith("$2"));
            // 验证密码不是明文
            assertNotEquals("MySecure@123", savedUser.getPassword());
        }

        @Test
        @DisplayName("注册成功 - 验证默认字段值")
        void register_ShouldSetDefaultValues() {
            RegisterDTO registerDTO = new RegisterDTO()
                    .setUsername("test_defaults")
                    .setPassword("Abc@123456")
                    .setEmail("test_defaults@example.com")
                    .setNickname("默认值测试");

            MockHttpServletResponse response = new MockHttpServletResponse();
            Response.Stream<Object> result = userAuthController.register(response, registerDTO);

            assertTrue(result.isSuccess());
            UserBaseInfoVO actualVO = (UserBaseInfoVO) result.getData();

            // 从数据库查询用户
            User savedUser = userMapper.selectById(actualVO.getId());

            // 验证默认值
            assertEquals(1, savedUser.getStatus()); // 状态默认为正常
            assertEquals(0, savedUser.getGender()); // 性别默认为未知
            assertNotNull(savedUser.getCreatedAt()); // 创建时间不为空
            assertNotNull(savedUser.getUpdatedAt()); // 更新时间不为空
            assertNull(savedUser.getDeletedAt()); // 删除时间为空（未删除）
        }
    }
}
