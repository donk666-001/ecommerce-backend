//package cn.ppsnav.user.seed;
//
//import cn.ppsnav.user.mapper.RoleMapper;
//import cn.ppsnav.user.mapper.UserMapper;
//import cn.ppsnav.user.model.entity.Role;
//import cn.ppsnav.user.model.entity.User;
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
//import org.springframework.test.context.TestPropertySource;
//
//import java.util.List;
//
///**
// * 测试专家账号种子数据
// * 服务启动后手动运行一次，向数据库插入测试专家账号
// * 账号：expert_test / 123456，privilege=200（认证专家）
// */
//@Slf4j
//@SpringBootTest
//@TestPropertySource(properties = "spring.jpa.hibernate.ddl-auto=none")
//class User_Expert_SeedDataTest {
//
//    @Autowired
//    private UserMapper userMapper;
//
//    @Autowired
//    private RoleMapper roleMapper;
//
//    @Autowired
//    private BCryptPasswordEncoder passwordEncoder;
//
//    @Test
//    void insertTestExpert() {
//        // 已存在则跳过，并打印 userId 供 ec-expert 种子数据使用
//        Long count = userMapper.selectCount(
//                new LambdaQueryWrapper<User>().eq(User::getUsername, "expert_test")
//        );
//        if (count > 0) {
//            User existing = userMapper.selectOne(
//                    new LambdaQueryWrapper<User>().eq(User::getUsername, "expert_test")
//            );
//            log.info("[SeedData] 测试专家账号已存在，跳过 | userId={}", existing.getId());
//            return;
//        }
//
//        // 创建测试专家用户
//        User user = new User();
//        user.setUsername("expert_test");
//        user.setPassword(passwordEncoder.encode("123456"));
//        user.setEmail("expert_test@mingyi.test");
//        user.setNickname("测试专家-张医生");
//        user.setStatus(1);
//        user.setGender(1);
//        userMapper.insert(user);
//
//        // 关联专家角色（privilege=200）
//        Role expertRole = roleMapper.selectOne(
//                new LambdaQueryWrapper<Role>().eq(Role::getCode, 200L)
//        );
//        if (expertRole != null) {
//            userMapper.insertUserRoleRelations(user.getId(), List.of(expertRole.getId()));
//        }
//
//        log.info("[SeedData] 测试专家账号创建成功 | username=expert_test | password=123456 | userId={}",
//                user.getId());
//    }
//}
