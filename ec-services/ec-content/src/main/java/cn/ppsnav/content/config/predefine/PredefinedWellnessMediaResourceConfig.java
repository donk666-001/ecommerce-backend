package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.WellnessMediaResource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 预定义养生智库媒体资源。
 * 用于初始化助眠音律与冥想引导音频。
 */
@Component
@Order(7)
public class PredefinedWellnessMediaResourceConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(w) FROM WellnessMediaResource w", Long.class).getSingleResult();
        if (count >= 6) {
            return;
        }

        List<WellnessMediaResource> resources = List.of(
                create("WM001", "深度睡眠白噪音", "助眠音律", "sleep_music", "助眠", "https://picsum.photos/800/600?random=143", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3", "帮助大脑快速进入休息状态。", "深夜入睡困难时可循环播放。"),
                create("WM002", "雨声助眠", "自然环境音", "sleep_music", "助眠", "https://picsum.photos/800/600?random=154", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-2.mp3", "柔和雨声帮助舒缓神经。", "适合睡前20分钟播放。"),
                create("WM003", "海浪放松音", "自然波动音", "sleep_music", "助眠", "https://picsum.photos/800/600?random=167", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-3.mp3", "模拟海浪节律，帮助放空思绪。", "适合浅睡、易醒人群。"),
                create("WM004", "睡前冥想引导", "冥想音频", "meditation_audio", "冥想", "https://picsum.photos/800/600?random=200", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-4.mp3", "通过呼吸和放松引导进入睡眠。", "焦虑或压力较大时使用。"),
                create("WM005", "情绪舒缓冥想", "正念引导", "meditation_audio", "冥想", "https://picsum.photos/800/600?random=166", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-5.mp3", "帮助缓解烦躁、焦虑与情绪波动。", "工作压力大时可每日练习。"),
                create("WM006", "呼吸放松练习", "呼吸引导", "meditation_audio", "冥想", "https://picsum.photos/800/600?random=177", "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-6.mp3", "通过腹式呼吸稳定情绪与节律。", "适合睡前或午后放松时练习。")
        );

        for (WellnessMediaResource resource : resources) {
            Long exist = entityManager.createQuery("SELECT COUNT(w) FROM WellnessMediaResource w WHERE w.mediaCode = :code", Long.class)
                    .setParameter("code", resource.getMediaCode())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(resource);
            }
        }
        entityManager.flush();
    }

    private WellnessMediaResource create(String code, String name, String type, String category, String mediaCategory,
                                         String cover, String url, String desc, String note) {
        WellnessMediaResource resource = new WellnessMediaResource();
        resource.setMediaCode(code);
        resource.setMediaName(name);
        resource.setMediaType(type);
        resource.setMediaCategory(mediaCategory);
        resource.setMediaUrl(url);
        resource.setDescription(desc + " " + note);
        resource.setStatus(1);
        return resource;
    }
}
