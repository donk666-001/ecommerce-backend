package community.config.predefine;

import community.model.entity.WellnessDynamic;
import community.model.entity.WellnessDynamicResource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(9)
public class PredefinedWellnessDynamicData implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        seedDynamics();
        entityManager.flush();
    }

    private void seedDynamics() {
        List<DynamicSeed> seeds = List.of(
                new DynamicSeed(1L, "今天喝了温水配清粥，整个人都舒服很多", "早上先喝温水，再吃清粥和鸡蛋，胃里暖暖的，状态也比较平稳。", null, 3, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=202")
                )),
                new DynamicSeed(2L, "今天做了山药莲子粥，真的很适合早上喝", "早上给自己煮了一锅山药莲子粥，口感很温润，吃完整个人都很舒服。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=201"),
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=200")
                )),
                new DynamicSeed(3L, "昨晚 23 点前睡觉，今天精神好多了", "坚持早睡后，早晨起床没有那么痛苦，白天状态也稳定很多。", null, 3, List.of()),
                new DynamicSeed(1L, "傍晚散步 20 分钟，晚上睡得很踏实", "最近我开始坚持饭后散步，晚上入睡更容易，睡眠也更深了。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=199")
                )),
                new DynamicSeed(2L, "傍晚散步 30 分钟，特别解压", "下班后出去走一走，吹吹风，心情会轻松很多。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=198")
                )),
                new DynamicSeed(3L, "小满时节，温水比冰饮更舒服", "最近我会尽量少碰冰饮，温水少量多次，身体负担小一些。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=111")
                ))
        );

        for (DynamicSeed seed : seeds) {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(d) FROM WellnessDynamic d WHERE d.userId = :userId AND d.content = :content", Long.class)
                    .setParameter("userId", seed.userId())
                    .setParameter("content", seed.content())
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            WellnessDynamic dynamic = new WellnessDynamic();
            dynamic.setUserId(seed.userId());
            dynamic.setContent(seed.content());
            dynamic.setCoverUrl(seed.coverUrl());
            dynamic.setDynamicType(seed.dynamicType());
            entityManager.persist(dynamic);
            entityManager.flush();

            for (ResourceSeed resourceSeed : seed.resources()) {
                WellnessDynamicResource resource = new WellnessDynamicResource();
                resource.setDynamicId(dynamic.getId());
                resource.setResourceType(resourceSeed.resourceType());
                resource.setUrl(resourceSeed.url());
                entityManager.persist(resource);
            }
        }
    }

    private record DynamicSeed(Long userId, String title, String content, String coverUrl, Integer dynamicType, List<ResourceSeed> resources) {}
    private record ResourceSeed(Integer resourceType, String url) {}
}
