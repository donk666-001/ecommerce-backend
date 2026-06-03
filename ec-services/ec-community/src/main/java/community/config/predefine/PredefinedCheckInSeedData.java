package community.config.predefine;

import community.model.entity.CheckInDailyContent;
import community.model.entity.CheckInMonthlyStat;
import community.model.entity.CheckInRecord;
import community.model.entity.CheckInRecordItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Component
@Order(7)
public class PredefinedCheckInSeedData implements CommandLineRunner {

    private static final long[] USER_IDS = {1L, 2L, 3L};

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        seedDailyContents();
        seedRecordsAndItems();
        seedMonthlyStats();
        entityManager.flush();
    }

    private void seedDailyContents() {
        for (Long userId : USER_IDS) {
            List<DailySeed> seeds = userId == 1L ? user1DailySeeds() : (userId == 2L ? user2DailySeeds() : user3DailySeeds());
            for (DailySeed seed : seeds) {
                Long count = entityManager.createQuery(
                                "SELECT COUNT(c) FROM CheckInDailyContent c WHERE c.userId = :userId AND c.targetTitle = :title", Long.class)
                        .setParameter("userId", userId)
                        .setParameter("title", seed.targetTitle())
                        .getSingleResult();
                if (count != null && count > 0) {
                    continue;
                }

                CheckInDailyContent content = new CheckInDailyContent();
                content.setUserId(userId);
                content.setTargetTitle(seed.targetTitle());
                content.setContent(seed.content());
                content.setStatus(seed.status());
                content.setSortOrder(seed.sortOrder());
                entityManager.persist(content);
            }
        }
    }

    private void seedRecordsAndItems() {
        for (Long userId : USER_IDS) {
            List<RecordSeed> seeds = userId == 1L ? user1RecordSeeds() : (userId == 2L ? user2RecordSeeds() : user3RecordSeeds());
            for (RecordSeed seed : seeds) {
                Long count = entityManager.createQuery(
                                "SELECT COUNT(r) FROM CheckInRecord r WHERE r.userId = :userId AND r.checkinDate = :checkinDate", Long.class)
                        .setParameter("userId", userId)
                        .setParameter("checkinDate", seed.checkinDate())
                        .getSingleResult();
                if (count != null && count > 0) {
                    continue;
                }

                CheckInRecord record = new CheckInRecord();
                record.setUserId(userId);
                record.setCheckinDate(seed.checkinDate());
                record.setTotalScore(seed.totalScore());
                record.setCompletedCount(seed.completedCount());
                record.setTotalCount(seed.totalCount());
                record.setIsCompleted(seed.completedCount() >= seed.totalCount() ? 1 : 0);
                record.setMood(seed.mood());
                entityManager.persist(record);
                entityManager.flush();

                for (ItemSeed itemSeed : seed.items()) {
                    CheckInRecordItem item = new CheckInRecordItem();
                    item.setRecordId(record.getId());
                    item.setTaskCode(itemSeed.taskCode());
                    item.setTaskName(itemSeed.targetTitle());
                    item.setTargetValue(itemSeed.targetValue());
                    item.setCurrentValue(itemSeed.currentValue());
                    item.setIsCompleted(Integer.valueOf(1).equals(itemSeed.completed()) ? 1 : 0);
                    item.setScore(itemSeed.score());
                    entityManager.persist(item);
                }
            }
        }
    }

    private void seedMonthlyStats() {
        for (Long userId : USER_IDS) {
            YearMonth month = YearMonth.of(2026, 6);
            LocalDate monthStart = month.atDay(1);
            Long count = entityManager.createQuery(
                            "SELECT COUNT(m) FROM CheckInMonthlyStat m WHERE m.userId = :userId AND m.statMonth = :month", Long.class)
                    .setParameter("userId", userId)
                    .setParameter("month", monthStart)
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            CheckInMonthlyStat stat = new CheckInMonthlyStat();
            stat.setUserId(userId);
            stat.setStatMonth(monthStart);
            if (userId == 1L) {
                stat.setCompletedDays(20);
                stat.setTotalScore(200);
            } else if (userId == 2L) {
                stat.setCompletedDays(18);
                stat.setTotalScore(180);
            } else {
                stat.setCompletedDays(14);
                stat.setTotalScore(140);
            }
            entityManager.persist(stat);
        }
    }

    private List<DailySeed> user1DailySeeds() {
        return List.of(
                new DailySeed("早起", "7:00 前起床", 1, 1),
                new DailySeed("喝水", "今天喝够 8 杯水", 1, 2),
                new DailySeed("运动", "完成 30 分钟快走", 1, 3),
                new DailySeed("冥想", "睡前冥想 10 分钟", 1, 4),
                new DailySeed("饮食", "晚餐少油少辣", 1, 5),
                new DailySeed("早睡", "23:00 前入睡", 0, 6)
        );
    }

    private List<DailySeed> user2DailySeeds() {
        return List.of(
                new DailySeed("早起", "7:10 前起床", 1, 1),
                new DailySeed("喝水", "今天喝够 8 杯水", 1, 2),
                new DailySeed("运动", "完成 30 分钟快走", 1, 3),
                new DailySeed("冥想", "睡前冥想 10 分钟", 0, 4),
                new DailySeed("饮食", "晚餐少油少辣", 1, 5),
                new DailySeed("早睡", "23:00 前入睡", 0, 6)
        );
    }

    private List<DailySeed> user3DailySeeds() {
        return List.of(
                new DailySeed("早起", "7:30 前起床", 0, 1),
                new DailySeed("喝水", "今天喝够 6 杯水", 1, 2),
                new DailySeed("运动", "完成 20 分钟拉伸", 1, 3),
                new DailySeed("冥想", "睡前呼吸练习 5 分钟", 1, 4),
                new DailySeed("饮食", "午餐清淡少甜", 0, 5),
                new DailySeed("早睡", "23:30 前放下手机", 0, 6)
        );
    }

    private List<RecordSeed> user1RecordSeeds() {
        return List.of(
                new RecordSeed(LocalDate.of(2026, 5, 29), 55, 5, 6, 1, 1, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 10, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 5)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 30), 60, 6, 6, 2, 2, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 10, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 1, 1, 10)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 31), 50, 5, 6, 1, 1, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 0, 0, 0),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 1, 1, 10)
                ))
        );
    }

    private List<RecordSeed> user2RecordSeeds() {
        return List.of(
                new RecordSeed(LocalDate.of(2026, 5, 29), 40, 4, 6, 1, 1, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 0, 0, 0),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 0)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 30), 50, 5, 6, 2, 2, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 10, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 0)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 31), 60, 6, 6, 1, 1, List.of(
                        new ItemSeed("early_rise", "早起", 1, 1, 1, 10),
                        new ItemSeed("drink_water", "喝水", 8, 8, 1, 10),
                        new ItemSeed("exercise", "运动", 30, 30, 1, 10),
                        new ItemSeed("meditation", "冥想", 10, 10, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 1, 1, 10),
                        new ItemSeed("sleep_early", "早睡", 1, 1, 1, 10)
                ))
        );
    }

    private List<RecordSeed> user3RecordSeeds() {
        return List.of(
                new RecordSeed(LocalDate.of(2026, 5, 28), 20, 2, 6, 3, 3, List.of(
                        new ItemSeed("early_rise", "早起", 1, 0, 0, 0),
                        new ItemSeed("drink_water", "喝水", 6, 6, 1, 10),
                        new ItemSeed("exercise", "运动", 20, 20, 1, 10),
                        new ItemSeed("meditation", "冥想", 5, 0, 0, 0),
                        new ItemSeed("diet", "饮食", 1, 0, 0, 0),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 0)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 29), 30, 3, 6, 4, 4, List.of(
                        new ItemSeed("early_rise", "早起", 1, 0, 0, 0),
                        new ItemSeed("drink_water", "喝水", 6, 6, 1, 10),
                        new ItemSeed("exercise", "运动", 20, 20, 1, 10),
                        new ItemSeed("meditation", "冥想", 5, 5, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 0, 0, 0),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 0)
                )),
                new RecordSeed(LocalDate.of(2026, 5, 30), 40, 4, 6, 2, 2, List.of(
                        new ItemSeed("early_rise", "早起", 1, 0, 0, 0),
                        new ItemSeed("drink_water", "喝水", 6, 6, 1, 10),
                        new ItemSeed("exercise", "运动", 20, 20, 1, 10),
                        new ItemSeed("meditation", "冥想", 5, 5, 1, 10),
                        new ItemSeed("diet", "饮食", 1, 0, 0, 0),
                        new ItemSeed("sleep_early", "早睡", 1, 0, 0, 0)
                ))
        );
    }

    private record DailySeed(String targetTitle, String content, Integer status, Integer sortOrder) {}
    private record ItemSeed(String taskCode, String targetTitle, Integer targetValue, Integer currentValue, Integer completed, Integer score) {}
    private record RecordSeed(LocalDate checkinDate, Integer totalScore, Integer completedCount, Integer totalCount, Integer mood, Integer moodText, List<ItemSeed> items) {}
}
