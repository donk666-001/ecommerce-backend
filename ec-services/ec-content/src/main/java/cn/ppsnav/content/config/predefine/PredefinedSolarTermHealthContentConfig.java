package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.SolarTerm;
import cn.ppsnav.content.model.entity.SolarTermHealthContent;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * 预定义节气养生内容配置类
 * 启动时为每个节气补齐 饮食/起居/运动/情志 4种类型内容（每种至少1项）
 */
@Component
@Order(2)
public class PredefinedSolarTermHealthContentConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        List<SolarTerm> terms = entityManager.createQuery("SELECT s FROM SolarTerm s ORDER BY s.termNo", SolarTerm.class)
                .getResultList();

        if (terms.isEmpty()) {
            return;
        }

        for (SolarTerm term : terms) {
            ensureTypeContent(term, 1, "清润饮食", "🥗", "饮食宜清淡，少辛辣油腻，可选当令蔬果与温和汤粥，帮助脾胃运化。");
            ensureTypeContent(term, 2, "规律作息", "🛌", "建议早睡早起，顺应节气变化增减衣物，避免熬夜与久坐，保持起居有常。");
            ensureTypeContent(term, 3, "适度运动", "🧘", "以微汗为度，可选择散步、八段锦、太极等温和运动，避免大汗淋漓后受风。");
            ensureTypeContent(term, 4, "调畅情志", "🌿", "保持心态平和，减少急躁焦虑，可通过深呼吸、静坐或户外放松疏解情绪。");
        }

        entityManager.flush();
    }

    private void ensureTypeContent(SolarTerm term, Integer contentType, String title, String icon, String text) {
        Long count = entityManager.createQuery(
                        "SELECT COUNT(c) FROM SolarTermHealthContent c WHERE c.solarTerm.id = :termId AND c.contentType = :contentType", Long.class)
                .setParameter("termId", term.getId())
                .setParameter("contentType", contentType)
                .getSingleResult();

        if (count > 0) {
            return;
        }

        SolarTermHealthContent content = new SolarTermHealthContent();
        content.setSolarTermId(term.getId());
        content.setContentType(contentType);
        content.setContentTitle(title);
        content.setContentIcon(icon);
        content.setContentText(term.getTermName() + "养生建议：" + text);
        content.setSortOrder(1);

        entityManager.persist(content);
    }
}
