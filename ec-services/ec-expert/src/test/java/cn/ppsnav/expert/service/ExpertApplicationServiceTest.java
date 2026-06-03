//package cn.ppsnav.expert.service;
//
//import cn.ppsnav.common.core.exception.BusinessException;
//import cn.ppsnav.expert.mapper.ExpertApplicationMapper;
//import cn.ppsnav.expert.model.dto.AttachmentDTO;
//import cn.ppsnav.expert.model.dto.SubmitApplicationRequest;
//import cn.ppsnav.expert.model.entity.ExpertApplication;
//import cn.ppsnav.expert.model.enums.ApplicationStatus;
//import cn.ppsnav.expert.model.enums.RoleType;
//import cn.ppsnav.expert.service.impl.ExpertApplicationServiceImpl;
//import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
//import org.junit.jupiter.api.BeforeEach;
//import org.junit.jupiter.api.Test;
//import org.junit.jupiter.api.extension.ExtendWith;
//import org.mockito.Mock;
//import org.mockito.junit.jupiter.MockitoExtension;
//
//import java.util.List;
//
//import static org.assertj.core.api.Assertions.assertThatThrownBy;
//import static org.mockito.ArgumentMatchers.any;
//import static org.mockito.Mockito.when;
//
//@ExtendWith(MockitoExtension.class)
//class ExpertApplicationServiceTest {
//
//    @Mock
//    private ExpertApplicationMapper baseMapper;
//
//    private ExpertApplicationServiceImpl service;
//
//    @BeforeEach
//    void setUp() throws Exception {
//        service = new ExpertApplicationServiceImpl(null, null, null, null);
//
//        // 反射注入 baseMapper（CrudRepository 的 protected 字段）
//        setField(service, "baseMapper", baseMapper);
//        // 反射注入 mapperClass（AbstractRepository 的 private 字段），
//        // 避免 getMapperClass() 尝试从 MyBatis 代理中获取班级信息
//        setField(service, "mapperClass", ExpertApplicationMapper.class);
//    }
//
//    /** 在类层次结构中查找并设置字段值 */
//    private static void setField(Object target, String fieldName, Object value) throws Exception {
//        Class<?> clazz = target.getClass();
//        while (clazz != null && clazz != Object.class) {
//            try {
//                java.lang.reflect.Field f = clazz.getDeclaredField(fieldName);
//                f.setAccessible(true);
//                f.set(target, value);
//                return;
//            } catch (NoSuchFieldException e) {
//                clazz = clazz.getSuperclass();
//            }
//        }
//        throw new NoSuchFieldException(fieldName + " not found in hierarchy of " + target.getClass().getName());
//    }
//
//    private SubmitApplicationRequest validDoctorRequest() {
//        SubmitApplicationRequest req = new SubmitApplicationRequest();
//        req.setRoleType(RoleType.DOCTOR);
//        req.setRealName("张三");
//        req.setBio("从事中医临床 20 年，擅长调理亚健康。");
//        AttachmentDTO a1 = new AttachmentDTO(); a1.setDocType("id_card_front"); a1.setObjectKey("k1"); a1.setFileName("f1.jpg"); a1.setSize(1000L);
//        AttachmentDTO a2 = new AttachmentDTO(); a2.setDocType("id_card_back");  a2.setObjectKey("k2"); a2.setFileName("f2.jpg"); a2.setSize(1000L);
//        AttachmentDTO a3 = new AttachmentDTO(); a3.setDocType("medical_license"); a3.setObjectKey("k3"); a3.setFileName("f3.jpg"); a3.setSize(1000L);
//        AttachmentDTO a4 = new AttachmentDTO(); a4.setDocType("practice_cert"); a4.setObjectKey("k4"); a4.setFileName("f4.jpg"); a4.setSize(1000L);
//        req.setAttachments(List.of(a1, a2, a3, a4));
//        return req;
//    }
//
//    @Test
//    void submitApplication_throwsWhen_duplicateActiveApplication() {
//        ExpertApplication existing = new ExpertApplication();
//        existing.setStatus(ApplicationStatus.SUBMITTED);
//        when(baseMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);
//
//        assertThatThrownBy(() -> service.submitApplication(1L, validDoctorRequest()))
//                .isInstanceOf(BusinessException.class)
//                .hasMessageContaining("申请已提交");
//    }
//
//    @Test
//    void submitApplication_throwsWhen_missingRequiredDocType() {
//        when(baseMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);
//
//        SubmitApplicationRequest req = validDoctorRequest();
//        req.setAttachments(req.getAttachments().stream()
//                .filter(a -> !a.getDocType().equals("medical_license"))
//                .toList());
//
//        assertThatThrownBy(() -> service.submitApplication(1L, req))
//                .isInstanceOf(BusinessException.class)
//                .hasMessageContaining("medical_license");
//    }
//}
