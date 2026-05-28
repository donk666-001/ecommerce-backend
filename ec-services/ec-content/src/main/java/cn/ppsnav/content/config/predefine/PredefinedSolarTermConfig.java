package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.SolarTerm;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * 预定义节气配置类
 * 在应用启动时自动创建 24 节气基础数据
 */
@Component
@Order(1)
public class PredefinedSolarTermConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(s) FROM SolarTerm s", Long.class)
                .getSingleResult();

        if (count >= 24) {
            return;
        }

        List<SolarTerm> predefinedTerms = Arrays.asList(
                createTerm(1, "立春", LocalDateTime.of(2026, 2, 4, 0, 0), LocalDateTime.of(2026, 2, 18, 23, 59, 59), "春回大地，万物复苏。", "立春是二十四节气之首，气温回升，阳气渐生，宜早睡早起、舒展身心。"),
                createTerm(2, "雨水", LocalDateTime.of(2026, 2, 19, 0, 0), LocalDateTime.of(2026, 3, 4, 23, 59, 59), "降雨渐增，润泽万物。", "雨水时节湿气渐重，饮食宜健脾祛湿，起居注意防寒保暖。"),
                createTerm(3, "惊蛰", LocalDateTime.of(2026, 3, 5, 0, 0), LocalDateTime.of(2026, 3, 19, 23, 59, 59), "春雷始鸣，万物萌动。", "惊蛰阳气上升，适合适度运动、疏肝理气，保持情志舒畅。"),
                createTerm(4, "春分", LocalDateTime.of(2026, 3, 20, 0, 0), LocalDateTime.of(2026, 4, 3, 23, 59, 59), "昼夜平分，阴阳均衡。", "春分讲究阴阳平衡，饮食清淡，作息规律，避免情绪波动过大。"),
                createTerm(5, "清明", LocalDateTime.of(2026, 4, 4, 0, 0), LocalDateTime.of(2026, 4, 19, 23, 59, 59), "气清景明，生机盎然。", "清明时节风较大，宜养肝柔肝，适当踏青，调畅气机。"),
                createTerm(6, "谷雨", LocalDateTime.of(2026, 4, 20, 0, 0), LocalDateTime.of(2026, 5, 4, 23, 59, 59), "雨生百谷，滋养生长。", "谷雨湿热渐起，宜健脾化湿、清淡饮食，避免过食油腻辛辣。"),
                createTerm(7, "立夏", LocalDateTime.of(2026, 5, 5, 0, 0), LocalDateTime.of(2026, 5, 20, 23, 59, 59), "夏意初显，万物繁盛。", "立夏后心气渐旺，宜养心安神，适当午休，防止心火过盛。"),
                createTerm(8, "小满", LocalDateTime.of(2026, 5, 21, 0, 0), LocalDateTime.of(2026, 6, 4, 23, 59, 59), "麦粒渐满，未至全熟。", "小满湿热并见，宜清热利湿，饮食可适当增加苦味食物。"),
                createTerm(9, "芒种", LocalDateTime.of(2026, 6, 5, 0, 0), LocalDateTime.of(2026, 6, 20, 23, 59, 59), "有芒作物，忙于播种。", "芒种节气气候炎热，体力消耗增大，宜补气养阴、劳逸结合。"),
                createTerm(10, "夏至", LocalDateTime.of(2026, 6, 21, 0, 0), LocalDateTime.of(2026, 7, 6, 23, 59, 59), "白昼最长，阳极阴生。", "夏至重在护阳养阴，避免贪凉，保证睡眠与水分补充。"),
                createTerm(11, "小暑", LocalDateTime.of(2026, 7, 7, 0, 0), LocalDateTime.of(2026, 7, 21, 23, 59, 59), "暑气渐盛，未至极点。", "小暑宜清暑益气，适当出汗，避免长时间暴晒。"),
                createTerm(12, "大暑", LocalDateTime.of(2026, 7, 22, 0, 0), LocalDateTime.of(2026, 8, 6, 23, 59, 59), "一年最热，暑湿偏重。", "大暑时节应防暑祛湿，饮食清补，保持心平气和。"),
                createTerm(13, "立秋", LocalDateTime.of(2026, 8, 7, 0, 0), LocalDateTime.of(2026, 8, 22, 23, 59, 59), "秋气初起，暑热未尽。", "立秋宜润肺养阴，少辛增酸，预防秋燥。"),
                createTerm(14, "处暑", LocalDateTime.of(2026, 8, 23, 0, 0), LocalDateTime.of(2026, 9, 6, 23, 59, 59), "暑气渐退，秋意渐浓。", "处暑后昼夜温差增大，注意增减衣物，饮食宜润燥。"),
                createTerm(15, "白露", LocalDateTime.of(2026, 9, 7, 0, 0), LocalDateTime.of(2026, 9, 22, 23, 59, 59), "露凝而白，秋凉明显。", "白露时节寒凉渐起，宜温润养肺，避免受寒。"),
                createTerm(16, "秋分", LocalDateTime.of(2026, 9, 23, 0, 0), LocalDateTime.of(2026, 10, 7, 23, 59, 59), "昼夜再平，秋色过半。", "秋分注重收敛养神，运动宜平和，避免过度耗散。"),
                createTerm(17, "寒露", LocalDateTime.of(2026, 10, 8, 0, 0), LocalDateTime.of(2026, 10, 22, 23, 59, 59), "露寒将凝，凉意更重。", "寒露宜养阴防燥，兼顾保暖，保护脾胃与呼吸道。"),
                createTerm(18, "霜降", LocalDateTime.of(2026, 10, 23, 0, 0), LocalDateTime.of(2026, 11, 6, 23, 59, 59), "天气渐冷，初霜出现。", "霜降后宜温补，早睡早起，增强体质以御寒。"),
                createTerm(19, "立冬", LocalDateTime.of(2026, 11, 7, 0, 0), LocalDateTime.of(2026, 11, 21, 23, 59, 59), "冬季伊始，万物收藏。", "立冬重在藏养，宜温肾助阳，减少过度出汗。"),
                createTerm(20, "小雪", LocalDateTime.of(2026, 11, 22, 0, 0), LocalDateTime.of(2026, 12, 6, 23, 59, 59), "气温下降，降雪初见。", "小雪节气宜防寒保暖，饮食可适度温补。"),
                createTerm(21, "大雪", LocalDateTime.of(2026, 12, 7, 0, 0), LocalDateTime.of(2026, 12, 20, 23, 59, 59), "寒气更盛，雪量渐增。", "大雪宜补益肾阳，规律作息，避免寒邪侵袭。"),
                createTerm(22, "冬至", LocalDateTime.of(2026, 12, 21, 0, 0), LocalDateTime.of(2027, 1, 4, 23, 59, 59), "阴极阳生，冬令关键。", "冬至是进补时机，宜温阳养藏，保持心情安宁。"),
                createTerm(23, "小寒", LocalDateTime.of(2027, 1, 5, 0, 0), LocalDateTime.of(2027, 1, 19, 23, 59, 59), "天气寒冷，渐入严冬。", "小寒宜防寒护阳，适当温补，注意足部与腰腹保暖。"),
                createTerm(24, "大寒", LocalDateTime.of(2027, 1, 20, 0, 0), LocalDateTime.of(2027, 2, 3, 23, 59, 59), "岁寒最重，冬将尽。", "大寒是一年最冷时段，宜温补驱寒，静养神气，蓄积能量迎春。")
        );

        for (SolarTerm term : predefinedTerms) {
            Long exist = entityManager.createQuery(
                            "SELECT COUNT(s) FROM SolarTerm s WHERE s.termNo = :termNo", Long.class)
                    .setParameter("termNo", term.getTermNo())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(term);
            }
        }

        entityManager.flush();
    }

    private SolarTerm createTerm(Integer termNo, String termName, LocalDateTime startTime, LocalDateTime endTime,
                                 String shortDesc, String longDesc) {
        SolarTerm term = new SolarTerm();
        term.setTermNo(termNo);
        term.setTermName(termName);
        term.setStartTime(startTime);
        term.setEndTime(endTime);
        term.setShortDesc(shortDesc);
        term.setLongDesc(longDesc);
        term.setStatus(1);
        return term;
    }
}
