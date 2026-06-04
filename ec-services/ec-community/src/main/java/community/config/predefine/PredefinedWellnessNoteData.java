package community.config.predefine;

import community.model.entity.WellnessNote;
import community.model.entity.WellnessNoteResource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(8)
public class PredefinedWellnessNoteData implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        seedNotes();
        entityManager.flush();
    }

    private void seedNotes() {
        List<NoteSeed> seeds = List.of(
                new NoteSeed(1L, "清晨温水配早餐，整天都更舒服", "我现在习惯每天起床先喝一杯温水，再吃一点清淡早餐，胃口和精神都更稳定。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=202")
                )),
                new NoteSeed(2L, "夏日清润汤，帮助我少油少燥", "最近几天我会做一些清淡的汤品，比如冬瓜薏米汤，喝完身体很舒服，也更不容易上火。", null, 1, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=100")
                )),
                new NoteSeed(3L, "23点前睡觉真的会更轻松", "我把睡觉时间从 00:30 调整到 23:00 后，白天精神明显好多了，晚上也不容易饿。", null, 2, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=202"),
                        new ResourceSeed(3, "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-7.mp3")
                )),
                new NoteSeed(1L, "饭后散步十分钟，睡眠更稳", "吃完饭出去慢走十分钟，回家之后身体会更放松，晚上睡觉也会更踏实。", null, 3, List.of(
                        new ResourceSeed(2, "https://example.com/note/1-walk.mp4")
                )),
                new NoteSeed(2L, "每天快走 30 分钟，睡眠更稳", "我坚持傍晚快走 30 分钟，出汗但不累，晚上睡得更踏实了，情绪也更平稳。", null, 3, List.of(
                        new ResourceSeed(2, "https://example.com/note/2-walk.mp4")
                )),
                new NoteSeed(3L, "情绪焦虑时，先做三分钟呼吸", "当心里很烦的时候，我会先放下手机，做三分钟慢呼吸，整个人会慢慢安静下来。", null, 4, List.of()),
                new NoteSeed(1L, "立夏之后，午睡十分钟很重要", "最近我发现午睡十分钟，下午精神会明显好很多，不会一到三点就昏昏沉沉。", null, 5, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=120")
                )),
                new NoteSeed(2L, "小满之后，饮水和饮食都要更温和", "到了小满，我会尽量少冰饮，多温水，饮食以清爽为主，身体会舒服很多。", null, 5, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=232")
                )),
                new NoteSeed(3L, "中医老师教我的泡脚小妙招", "睡前温水泡脚 15 分钟，对我这种容易手脚凉的人特别友好。", null, 6, List.of(
                        new ResourceSeed(1, "https://picsum.photos/800/600?random=134")
                ))
        );

        for (NoteSeed seed : seeds) {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(n) FROM WellnessNote n WHERE n.userId = :userId AND n.title = :title", Long.class)
                    .setParameter("userId", seed.userId())
                    .setParameter("title", seed.title())
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            WellnessNote note = new WellnessNote();
            note.setUserId(seed.userId());
            note.setTitle(seed.title());
            note.setContent(seed.content());
            note.setCoverUrl(seed.coverUrl());
            note.setNoteType(seed.noteType());
            entityManager.persist(note);
            entityManager.flush();

            for (ResourceSeed resourceSeed : seed.resources()) {
                WellnessNoteResource resource = new WellnessNoteResource();
                resource.setNoteId(note.getId());
                resource.setResourceType(resourceSeed.resourceType());
                resource.setUrl(resourceSeed.url());
                entityManager.persist(resource);
            }
        }
    }

    private record NoteSeed(Long userId, String title, String content, String coverUrl, Integer noteType, List<ResourceSeed> resources) {}
    private record ResourceSeed(Integer resourceType, String url) {}
}
