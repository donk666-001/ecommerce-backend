//package cn.ppsnav.notification;
//
//import cn.ppsnav.notification.model.entity.Notification;
//import cn.ppsnav.notification.service.NotificationService;
//import lombok.RequiredArgsConstructor;
//import lombok.extern.slf4j.Slf4j;
//import org.junit.jupiter.api.Disabled;
//import org.junit.jupiter.api.Test;
//import org.springframework.boot.test.context.SpringBootTest;
//
//import java.time.LocalDateTime;
//import java.util.List;
//import java.util.Map;
//import java.util.stream.IntStream;
//
//@Slf4j
//@SpringBootTest
//@RequiredArgsConstructor
//@Disabled("Manual seed utility. Remove @Disabled and run this test explicitly when demo notifications are needed.")
//class NotificationSeedDataTest {
//
//    private static final long[] PRESET_USER_IDS = {1L, 2L, 3L};
//    private static final int TARGET_COUNT = 12;
//
//    private final NotificationService notificationService;
//
//    @Test
//    void seedPresetUserNotifications() {
//        for (long userId : PRESET_USER_IDS) {
//            long existingCount = notificationService.lambdaQuery()
//                    .eq(Notification::getUserId, userId)
//                    .count();
//
//            int missingCount = (int) Math.max(0, TARGET_COUNT - existingCount);
//            if (missingCount <= 0) {
//                log.info("userId={} already has {} notifications, skipping", userId, existingCount);
//                continue;
//            }
//
//            List<Notification> notifications = buildDemoNotifications(userId, missingCount, existingCount);
//            notificationService.saveBatch(notifications);
//            log.info("seeded {} notifications for userId={}", notifications.size(), userId);
//        }
//    }
//
//    private List<Notification> buildDemoNotifications(long userId, int count, long existingCount) {
//        List<DemoTemplate> templates = List.of(
//                new DemoTemplate("expert.approved", "专家审核通过", "您的专家认证资料已审核通过，当前可正常使用专家功能。"),
//                new DemoTemplate("consult.transfer_request", "咨询已转人工", "您的咨询请求已成功转接人工专家，稍后将收到回复。"),
//                new DemoTemplate("system.notice", "系统公告", "平台将于今晚进行例行维护，届时部分功能可能短暂不可用。"),
//                new DemoTemplate("content.update", "内容已更新", "养生内容库已补充最新推荐，您可以前往查看。")
//        );
//
//        return IntStream.range(0, count)
//                .mapToObj(index -> {
//                    int absoluteIndex = (int) existingCount + index;
//                    DemoTemplate template = templates.get(absoluteIndex % templates.size());
//
//                    Notification notification = new Notification();
//                    notification.setUserId(userId);
//                    notification.setType(template.type());
//                    notification.setTitle(template.title() + " #" + (absoluteIndex + 1));
//                    notification.setBody(template.body());
//                    notification.setPayload(Map.of(
//                            "demo", true,
//                            "userId", userId,
//                            "sequence", absoluteIndex + 1
//                    ));
//                    notification.setIsRead((absoluteIndex % 3) != 0);
//                    notification.setCreatedAt(LocalDateTime.now().minusHours(absoluteIndex * 2L));
//                    return notification;
//                })
//                .toList();
//    }
//
//    private record DemoTemplate(String type, String title, String body) {
//    }
//}
