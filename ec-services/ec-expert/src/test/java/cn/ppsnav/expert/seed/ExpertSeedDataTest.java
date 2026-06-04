//package cn.ppsnav.expert.seed;
//
//import cn.ppsnav.expert.mapper.ExpertMapper;
//import cn.ppsnav.expert.model.entity.Expert;
//import cn.ppsnav.expert.model.enums.ExpertStatus;
//import cn.ppsnav.expert.model.enums.RoleType;
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.Test;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.time.LocalDateTime;
//
///**
// * 测试专家记录种子数据
// * 前提：先运行 ec-user 的 ExpertSeedDataTest，确认测试专家用户已创建并记录其 userId
// * 将下方 TEST_USER_ID 改为实际 userId 后运行一次即可
// */
//@Slf4j
//@SpringBootTest
//class ExpertSeedDataTest {
//
//    /** 运行 ec-user ExpertSeedDataTest 后，从日志中获取 userId 填入此处 */
//    private static final Long TEST_USER_ID = 5L;
//
//    @Autowired
//    private ExpertMapper expertMapper;
//
//    @Test
//    void insertTestExpert() {
//        // 已存在则跳过
//        Long count = expertMapper.selectCount(
//                new LambdaQueryWrapper<Expert>().eq(Expert::getUserId, TEST_USER_ID)
//        );
//        if (count > 0) {
//            log.info("[SeedData] 测试专家记录已存在，跳过 | userId={}", TEST_USER_ID);
//            return;
//        }
//
//        LocalDateTime now = LocalDateTime.now();
//        Expert expert = new Expert();
//        expert.setUserId(TEST_USER_ID);
//        expert.setRoleType(RoleType.DOCTOR);
//        expert.setRealName("张医生");
//        expert.setBio("擅长心血管疾病诊疗，从医20年，专注中西医结合治疗。");
//        expert.setStatus(ExpertStatus.APPROVED);
//        expert.setApprovedAt(now);
//        expert.setLastActiveAt(now);
//        // @CreationTimestamp 仅 JPA 生效，MyBatis-Plus insert 需手动赋值
//        expert.setCreatedAt(now);
//        expert.setUpdatedAt(now);
//        expertMapper.insert(expert);
//        log.info("[SeedData] 测试专家记录创建成功 | userId={} | expertId={}", TEST_USER_ID, expert.getId());
//    }
//}
