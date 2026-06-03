package community.config.predefine;

import community.model.entity.CheckInMilestoneConfig;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(6)
public class PredefinedCheckInConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        initMilestoneConfigs();
        entityManager.flush();
    }

    private void initMilestoneConfigs() {
        List<MilestoneSeed> seeds = List.of(
                new MilestoneSeed(7, "初心", "badge", "连续打卡7天徽章"),
                new MilestoneSeed(21, "坚持", "badge", "连续打卡21天徽章"),
                new MilestoneSeed(30, "而立", "badge", "连续打卡30天徽章"),
                new MilestoneSeed(100, "恒心", "badge", "连续打卡100天徽章")
        );

        for (MilestoneSeed seed : seeds) {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(c) FROM CheckInMilestoneConfig c WHERE c.milestoneDays = :days", Long.class)
                    .setParameter("days", seed.days())
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            CheckInMilestoneConfig config = new CheckInMilestoneConfig();
            config.setMilestoneDays(seed.days());
            config.setMilestoneName(seed.name());
            config.setRewardType(seed.rewardType());
            config.setRewardContent(seed.rewardContent());
            config.setStatus(1);
            entityManager.persist(config);
        }
    }

    private record MilestoneSeed(Integer days, String name, String rewardType, String rewardContent) {}
}
