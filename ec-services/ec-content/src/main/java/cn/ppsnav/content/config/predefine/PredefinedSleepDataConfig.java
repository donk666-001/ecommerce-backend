package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.RoutineAdvice;
import cn.ppsnav.content.model.entity.SleepRecord;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

/**
 * 导入用户 ID=1 的睡眠记录和作息建议数据
 */
@Component
@Order(4)
public class PredefinedSleepDataConfig implements CommandLineRunner {

    private static final Long USER_ID = 1L;
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull @NonNull ... args) {
        importSleepRecords();
        importRoutineAdvices();
        entityManager.flush();
    }

    private void importSleepRecords() {
        List<SleepSeed> seeds = Arrays.asList(
                new SleepSeed(LocalDate.of(2026, 5, 18), "23:10", "06:35", 4, "[\"入睡尚可\",\"醒后精神一般\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 19), "23:30", "06:50", 4, "[\"入睡稍慢\",\"梦多\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 20), "22:50", "06:20", 5, "[\"沉睡\",\"起床清醒\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 21), "23:20", "06:40", 4, "[\"普通\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 22), "23:05", "06:30", 4, "[\"入睡较快\",\"夜醒一次\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 23), "23:40", "07:00", 3, "[\"入睡偏晚\",\"起床略困\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 24), "23:00", "06:25", 4, "[\"作息稳定\"]"),
                new SleepSeed(LocalDate.of(2026, 5, 25), "22:55", "06:15", 5, "[\"状态良好\",\"精力充沛\"]")
        );

        for (SleepSeed seed : seeds) {
            Long exist = entityManager.createQuery(
                            "SELECT COUNT(s) FROM SleepRecord s WHERE s.userId = :userId AND s.recordDate = :recordDate", Long.class)
                    .setParameter("userId", USER_ID)
                    .setParameter("recordDate", seed.recordDate)
                    .getSingleResult();
            if (exist > 0) {
                continue;
            }

            SleepRecord record = new SleepRecord();
            record.setUserId(USER_ID);
            record.setRecordDate(seed.recordDate);
            record.setSleepTime(seed.recordDate.atTime(Integer.parseInt(seed.sleepTime.split(":")[0]), Integer.parseInt(seed.sleepTime.split(":")[1])));
            record.setWakeTime(seed.recordDate.plusDays(1).atTime(Integer.parseInt(seed.wakeTime.split(":")[0]), Integer.parseInt(seed.wakeTime.split(":")[1])));
            record.setSleepMinutes((int) java.time.Duration.between(record.getSleepTime(), record.getWakeTime()).toMinutes());
            record.setSleepQuality(seed.sleepQuality);
            record.setSleepStage("core");
            record.setSleepTagsJson(seed.tagsJson);
            entityManager.persist(record);
        }
    }

    private void importRoutineAdvices() {
        List<RoutineSeed> seeds = Arrays.asList(
                new RoutineSeed(LocalDate.of(2026, 5, 18), "立夏", "夏初养心，作息宜清和", "[{\"time\":\"06:30\",\"title\":\"起床\",\"detail\":\"温水一杯，舒展筋骨\"},{\"time\":\"12:30\",\"title\":\"午休\",\"detail\":\"静卧20分钟\"},{\"time\":\"22:30\",\"title\":\"入睡\",\"detail\":\"关闭电子屏幕\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 19), "立夏", "少熬夜，多静养", "[{\"time\":\"06:20\",\"title\":\"晨起\",\"detail\":\"慢起床，深呼吸\"},{\"time\":\"13:00\",\"title\":\"午间\",\"detail\":\"闭目养神15分钟\"},{\"time\":\"22:20\",\"title\":\"睡前\",\"detail\":\"泡脚放松\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 20), "立夏", "平心静气，顺时而作", "[{\"time\":\"06:40\",\"title\":\"起身\",\"detail\":\"先喝温水再活动\"},{\"time\":\"12:40\",\"title\":\"午休\",\"detail\":\"不超过30分钟\"},{\"time\":\"22:40\",\"title\":\"熄灯\",\"detail\":\"提前放松心情\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 21), "小满", "湿热渐起，规律作息", "[{\"time\":\"06:20\",\"title\":\"晨起\",\"detail\":\"早起散步10分钟\"},{\"time\":\"12:30\",\"title\":\"午间\",\"detail\":\"小憩20分钟\"},{\"time\":\"22:30\",\"title\":\"睡前\",\"detail\":\"减少手机刺激\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 22), "小满", "养心安神，少思少虑", "[{\"time\":\"06:25\",\"title\":\"起床\",\"detail\":\"慢慢起身\"},{\"time\":\"13:00\",\"title\":\"午休\",\"detail\":\"静卧15分钟\"},{\"time\":\"22:25\",\"title\":\"入睡\",\"detail\":\"保持卧室凉爽\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 23), "小满", "保持节律，避免晚睡", "[{\"time\":\"06:50\",\"title\":\"晨起\",\"detail\":\"延后起床需补觉\"},{\"time\":\"12:50\",\"title\":\"午休\",\"detail\":\"适度补眠\"},{\"time\":\"22:50\",\"title\":\"夜间\",\"detail\":\"提前关灯\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 24), "小满", "起居有常，饮食清淡", "[{\"time\":\"06:20\",\"title\":\"起床\",\"detail\":\"起身后拉伸\"},{\"time\":\"12:20\",\"title\":\"午休\",\"detail\":\"20分钟恢复精神\"},{\"time\":\"22:30\",\"title\":\"睡前\",\"detail\":\"温水泡脚\"}]"),
                new RoutineSeed(LocalDate.of(2026, 5, 25), "小满", "日间轻动，夜晚早眠", "[{\"time\":\"06:15\",\"title\":\"晨起\",\"detail\":\"开窗通风\"},{\"time\":\"12:45\",\"title\":\"午休\",\"detail\":\"闭目养神20分钟\"},{\"time\":\"22:15\",\"title\":\"入睡\",\"detail\":\"尽早放松\"}]")
        );

        for (RoutineSeed seed : seeds) {
            Long exist = entityManager.createQuery(
                            "SELECT COUNT(r) FROM RoutineAdvice r WHERE r.userId = :userId AND r.adviceDate = :adviceDate", Long.class)
                    .setParameter("userId", USER_ID)
                    .setParameter("adviceDate", seed.adviceDate)
                    .getSingleResult();
            if (exist > 0) {
                continue;
            }

            RoutineAdvice advice = new RoutineAdvice();
            advice.setUserId(USER_ID);
            advice.setAdviceDate(seed.adviceDate);
            advice.setSolarTermName(seed.solarTermName);
            advice.setSummary(seed.summary);
            advice.setDailyTimelineJson(seed.timelineJson);
            advice.setStatus(1);
            entityManager.persist(advice);
        }
    }

    private record SleepSeed(LocalDate recordDate, String sleepTime, String wakeTime, Integer sleepQuality, String tagsJson) {}
    private record RoutineSeed(LocalDate adviceDate, String solarTermName, String summary, String timelineJson) {}
}
