package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.MeditationContent;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(5)
public class PredefinedMeditationContentConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(m) FROM MeditationContent m", Long.class).getSingleResult();
        if (count >= 4) {
            return;
        }

        List<MeditationContent> contents = List.of(
                create("MC001", "睡前放松冥想", "10分钟帮助入睡", "audio", "sleep_relief", "https://picsum.photos/800/600?random=120", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-8.mp3", null, "引导呼吸放松，帮助身体进入睡眠状态。", 10, "[\"冥想\",\"放松\",\"睡眠\"]", null, null, "浅睡型"),
                create("MC002", "情绪舒缓冥想", "减压放松练习", "audio", "stress_relief", "https://picsum.photos/800/600?random=132", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-9.mp3", null, "适合情绪波动时进行的正念练习。", 12, "[\"情绪\",\"减压\"]", null, null, null),
                create("MC003", "呼吸练习引导", "稳定心率与呼吸", "video", "breathing", "https://picsum.photos/800/600?random=232", null, "https://example.com/video/meditation-3.mp4", "通过腹式呼吸帮助稳定身心。", 8, "[\"呼吸\",\"放松\"]", null, null, "浅睡型"),
                create("MC004", "正念减压引导", "压力大时的专注练习", "text", "mindfulness", "https://picsum.photos/800/600?random=199", null, null, "正念觉察练习，帮助减少思绪干扰。", 15, "[\"正念\",\"压力\"]", null, null, null)
        );

        for (MeditationContent content : contents) {
            Long exist = entityManager.createQuery("SELECT COUNT(m) FROM MeditationContent m WHERE m.contentCode = :code", Long.class)
                    .setParameter("code", content.getContentCode())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(content);
            }
        }
        entityManager.flush();
    }

    private MeditationContent create(String code, String title, String subtitle, String type, String category, String cover,
                                     String audioUrl, String videoUrl, String scriptText, Integer duration, String tagJson,
                                     String targetConstitution, Integer targetCyclePhase, String targetSleepType) {
        MeditationContent content = new MeditationContent();
        content.setContentCode(code);
        content.setContentTitle(title);
        content.setContentSubtitle(subtitle);
        content.setContentType(type);
        content.setContentCategory(category);
        content.setContentCover(cover);
        content.setAudioUrl(audioUrl);
        content.setVideoUrl(videoUrl);
        content.setScriptText(scriptText);
        content.setDurationMinutes(duration);
        content.setTagJson(tagJson);
        content.setTargetConstitution(targetConstitution);
        content.setTargetCyclePhase(targetCyclePhase);
        content.setTargetSleepType(targetSleepType);
        content.setStatus(1);
        return content;
    }
}
