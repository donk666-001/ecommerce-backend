package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.MenstrualHealthPlan;
import cn.ppsnav.content.model.enums.MenstrualCyclePhase;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 预定义经期养生方案。
 * 对应数据库表：menstrual_health_plan
 * 用于初始化月经期、卵泡期、排卵期、黄体期四个阶段的养生方案。
 */
@Component
@Order(4)
public class PredefinedMenstrualHealthPlanConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        Long count = entityManager.createQuery("SELECT COUNT(m) FROM MenstrualHealthPlan m", Long.class)
                .getSingleResult();
        if (count >= 12) {
            return;
        }

        List<MenstrualHealthPlan> plans = List.of(
                createPlan(MenstrualCyclePhase.MENSTRUAL.getCode(), "温补脾胃", "月经期宜温热饮食，少生冷，多温粥与汤羹，帮助脾胃运化。", 1),
                createPlan(MenstrualCyclePhase.MENSTRUAL.getCode(), "疏肝理气", "适度舒缓情绪，避免急躁与熬夜，帮助气血运行顺畅。", 2),
                createPlan(MenstrualCyclePhase.MENSTRUAL.getCode(), "安神止痛", "可温敷腹部，睡前泡脚，配合深呼吸减轻不适。", 3),

                createPlan(MenstrualCyclePhase.FOLLICULAR.getCode(), "平衡激素", "卵泡期注意规律作息，饮食均衡，避免过度刺激。", 1),
                createPlan(MenstrualCyclePhase.FOLLICULAR.getCode(), "疏肝解郁", "适合做一些舒展运动，保持心情轻松，减少压力。", 2),
                createPlan(MenstrualCyclePhase.FOLLICULAR.getCode(), "补气养血", "可适量补充优质蛋白与铁元素，帮助身体恢复。", 3),

                createPlan(MenstrualCyclePhase.OVULATION.getCode(), "规律作息", "排卵期仍需保持作息规律，避免长期熬夜和过劳。", 1),
                createPlan(MenstrualCyclePhase.OVULATION.getCode(), "健脾祛湿", "饮食宜清淡，少油腻甜食，帮助减少湿气堆积。", 2),
                createPlan(MenstrualCyclePhase.OVULATION.getCode(), "适度运动", "可做快走、瑜伽、拉伸等温和运动，增强体质。", 3),

                createPlan(MenstrualCyclePhase.LUTEAL.getCode(), "提前调理", "黄体期前 3~5 天可提前进入调理状态，减少不适。", 1),
                createPlan(MenstrualCyclePhase.LUTEAL.getCode(), "少寒凉", "此阶段尽量少吃冰饮、生冷海鲜，避免刺激身体。", 2),
                createPlan(MenstrualCyclePhase.LUTEAL.getCode(), "缓解不适", "若有腹胀、胸闷、情绪波动，可通过热敷和散步缓解。", 3)
        );

        for (MenstrualHealthPlan plan : plans) {
            Long exist = entityManager.createQuery(
                            "SELECT COUNT(m) FROM MenstrualHealthPlan m WHERE m.cyclePhase = :cyclePhase AND m.planName = :planName", Long.class)
                    .setParameter("cyclePhase", plan.getCyclePhase())
                    .setParameter("planName", plan.getPlanName())
                    .getSingleResult();
            if (exist == 0) {
                entityManager.persist(plan);
            }
        }

        entityManager.flush();
    }

    private MenstrualHealthPlan createPlan(Integer cyclePhase, String name, String content, Integer sortOrder) {
        MenstrualHealthPlan plan = new MenstrualHealthPlan();
        plan.setCyclePhase(cyclePhase);
        plan.setPlanName(name);
        plan.setPlanContent(content);
        plan.setSortOrder(sortOrder);
        plan.setStatus(1);
        return plan;
    }
}
