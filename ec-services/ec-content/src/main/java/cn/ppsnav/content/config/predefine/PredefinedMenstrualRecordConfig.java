package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.MenstrualRecord;
import cn.ppsnav.content.model.entity.MenstrualRecordItem;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 预定义经期记录种子数据。
 * 将原始 menstrual_seed_user4_130_records.sql 中数据改为 user_id=1/2/3 的初始化数据。
 */
@Component
@Order(9)
public class PredefinedMenstrualRecordConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery(
                        "SELECT COUNT(m) FROM MenstrualRecord m WHERE m.userId IN (1, 2, 3)",
                        Long.class)
                .getSingleResult();
        if (count >= 130) {
            return;
        }

        LocalDate start = LocalDate.of(2026, 1, 19);
        while (!start.isAfter(LocalDate.of(2026, 5, 28))) {
            int dayOfMonth = start.getDayOfMonth();
            Long userId = switch (dayOfMonth % 3) {
                case 1 -> 1L;
                case 2 -> 2L;
                default -> 3L;
            };

            Integer cyclePhase = switch (dayOfMonth % 4) {
                case 1 -> 1;
                case 2 -> 2;
                case 3 -> 3;
                default -> 4;
            };
            Integer bodyStatus = switch (cyclePhase) {
                case 1 -> 6;
                case 2 -> 1;
                case 3 -> 4;
                default -> 2;
            };
            Integer painLevel = switch (cyclePhase) {
                case 1 -> 3;
                case 4 -> 2;
                default -> 1;
            };

            MenstrualRecord record = upsertRecord(userId, start, cyclePhase, bodyStatus, painLevel);
            upsertItem(record.getId(), bodyStatus, painLevel);
            start = start.plusDays(1);
        }

        entityManager.flush();
    }

    private MenstrualRecord upsertRecord(Long userId, LocalDate date, Integer cyclePhase, Integer bodyStatus, Integer painLevel) {
        List<MenstrualRecord> exists = entityManager.createQuery(
                        "SELECT m FROM MenstrualRecord m WHERE m.userId = :uid AND m.recordDate = :d",
                        MenstrualRecord.class)
                .setParameter("uid", userId)
                .setParameter("d", date)
                .setMaxResults(1)
                .getResultList();

        if (!exists.isEmpty()) {
            MenstrualRecord record = exists.get(0);
            record.setCyclePhase(cyclePhase);
            record.setBodyStatus(bodyStatus);
            record.setPainLevel(painLevel);
            entityManager.merge(record);
            return record;
        }

        MenstrualRecord record = new MenstrualRecord();
        record.setUserId(userId);
        record.setRecordDate(date);
        record.setCyclePhase(cyclePhase);
        record.setBodyStatus(bodyStatus);
        record.setPainLevel(painLevel);
        entityManager.persist(record);
        entityManager.flush();
        return record;
    }

    private void upsertItem(Long recordId, Integer bodyStatus, Integer painLevel) {
        Long exist = entityManager.createQuery(
                        "SELECT COUNT(i) FROM MenstrualRecordItem i WHERE i.recordId = :rid AND i.bodyStatus = :bs AND i.painLevel = :pl",
                        Long.class)
                .setParameter("rid", recordId)
                .setParameter("bs", bodyStatus)
                .setParameter("pl", painLevel)
                .getSingleResult();
        if (exist == 0) {
            MenstrualRecordItem item = new MenstrualRecordItem();
            item.setRecordId(recordId);
            item.setBodyStatus(bodyStatus);
            item.setPainLevel(painLevel);
            entityManager.persist(item);
        }
    }
}
