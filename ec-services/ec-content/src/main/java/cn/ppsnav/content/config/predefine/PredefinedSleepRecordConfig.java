package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.SleepRecord;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 预定义睡眠记录种子数据。
 * 将原始 sleep_record.sql 中的数据按 userId=1/2/3 初始化。
 */
@Component
@Order(8)
public class PredefinedSleepRecordConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery(
                        "SELECT COUNT(s) FROM SleepRecord s WHERE s.userId IN (1, 2, 3)",
                        Long.class)
                .getSingleResult();
        if (count >= 35) {
            return;
        }

        List<SleepRecord> records = List.of(
                create(1L, LocalDateTime.of(2026, 5, 22, 23, 5), LocalDateTime.of(2026, 5, 23, 6, 30), 445, 4, "core", "[\"入睡较快\",\"夜醒一次\"]"),
                create(1L, LocalDateTime.of(2026, 5, 23, 23, 40), LocalDateTime.of(2026, 5, 24, 7, 0), 440, 3, "core", "[\"入睡偏晚\",\"起床略困\"]"),
                create(1L, LocalDateTime.of(2026, 5, 24, 23, 0), LocalDateTime.of(2026, 5, 25, 6, 25), 445, 4, "core", "[\"作息稳定\"]"),
                create(1L, LocalDateTime.of(2026, 5, 25, 22, 55), LocalDateTime.of(2026, 5, 26, 6, 15), 440, 5, "deep", "[\"沉睡\",\"精力充沛\"]"),
                create(1L, LocalDateTime.of(2026, 5, 26, 23, 12), LocalDateTime.of(2026, 5, 27, 6, 47), 455, 4, "core", "[\"入睡尚可\",\"醒后精神一般\"]"),
                create(1L, LocalDateTime.of(2026, 5, 27, 22, 50), LocalDateTime.of(2026, 5, 28, 6, 40), 470, 5, "deep", "[\"沉睡\",\"起床清醒\"]"),
                create(1L, LocalDateTime.of(2026, 5, 28, 23, 10), LocalDateTime.of(2026, 5, 29, 6, 40), 450, 4, "core", "[\"普通\",\"作息稳定\"]"),

                create(2L, LocalDateTime.of(2026, 5, 22, 22, 40), LocalDateTime.of(2026, 5, 23, 6, 50), 490, 5, "deep", "[\"沉睡\",\"起床清醒\"]"),
                create(2L, LocalDateTime.of(2026, 5, 23, 23, 15), LocalDateTime.of(2026, 5, 24, 6, 45), 450, 4, "core", "[\"入睡尚可\",\"夜醒一次\"]"),
                create(2L, LocalDateTime.of(2026, 5, 24, 23, 35), LocalDateTime.of(2026, 5, 25, 7, 5), 450, 4, "core", "[\"梦多\",\"醒后精神一般\"]"),
                create(2L, LocalDateTime.of(2026, 5, 25, 22, 55), LocalDateTime.of(2026, 5, 26, 6, 40), 465, 5, "deep", "[\"状态良好\",\"入睡快\"]"),
                create(2L, LocalDateTime.of(2026, 5, 26, 23, 20), LocalDateTime.of(2026, 5, 27, 6, 55), 455, 4, "core", "[\"普通\"]"),
                create(2L, LocalDateTime.of(2026, 5, 27, 22, 45), LocalDateTime.of(2026, 5, 28, 6, 35), 470, 5, "deep", "[\"沉睡\",\"精力充沛\"]"),
                create(2L, LocalDateTime.of(2026, 5, 28, 23, 10), LocalDateTime.of(2026, 5, 29, 6, 50), 460, 4, "core", "[\"入睡较快\",\"作息稳定\"]"),

                create(3L, LocalDateTime.of(2026, 5, 22, 23, 55), LocalDateTime.of(2026, 5, 23, 6, 20), 385, 3, "core", "[\"入睡偏晚\",\"早醒\"]"),
                create(3L, LocalDateTime.of(2026, 5, 23, 23, 30), LocalDateTime.of(2026, 5, 24, 6, 30), 420, 3, "core", "[\"多梦\",\"醒后精神一般\"]"),
                create(3L, LocalDateTime.of(2026, 5, 24, 23, 50), LocalDateTime.of(2026, 5, 25, 6, 35), 405, 3, "core", "[\"易醒\",\"夜醒一次\"]"),
                create(3L, LocalDateTime.of(2026, 5, 25, 23, 20), LocalDateTime.of(2026, 5, 26, 6, 30), 430, 4, "core", "[\"普通\"]"),
                create(3L, LocalDateTime.of(2026, 5, 26, 23, 45), LocalDateTime.of(2026, 5, 27, 6, 40), 415, 3, "core", "[\"入睡慢\",\"起床略困\"]"),
                create(3L, LocalDateTime.of(2026, 5, 27, 23, 15), LocalDateTime.of(2026, 5, 28, 6, 40), 445, 4, "core", "[\"入睡尚可\",\"醒后精神一般\"]"),
                create(3L, LocalDateTime.of(2026, 5, 28, 23, 25), LocalDateTime.of(2026, 5, 29, 6, 40), 435, 4, "core", "[\"普通\",\"作息稳定\"]")
        );

        for (SleepRecord record : records) {
            Long exist = entityManager.createQuery(
                            "SELECT COUNT(s) FROM SleepRecord s WHERE s.userId = :uid AND s.recordDate = :d AND s.sleepTime = :st",
                            Long.class)
                    .setParameter("uid", record.getUserId())
                    .setParameter("d", record.getRecordDate())
                    .setParameter("st", record.getSleepTime())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(record);
            }
        }
        entityManager.flush();
    }

    private SleepRecord create(Long userId, LocalDateTime sleepTime, LocalDateTime wakeTime, int minutes, int quality, String stage, String tags) {
        SleepRecord record = new SleepRecord();
        record.setUserId(userId);
        record.setRecordDate(sleepTime.toLocalDate());
        record.setSleepTime(sleepTime);
        record.setWakeTime(wakeTime);
        record.setSleepMinutes(minutes);
        record.setSleepQuality(quality);
        record.setSleepStage(stage);
        record.setSleepTagsJson(tags);
        return record;
    }
}
