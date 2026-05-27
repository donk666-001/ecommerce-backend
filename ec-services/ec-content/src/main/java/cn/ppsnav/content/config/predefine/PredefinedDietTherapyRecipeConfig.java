package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.DietTherapyRecipe;
import cn.ppsnav.content.model.entity.SolarTerm;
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
 * 预定义食疗方配置类
 * 启动时为每个节气补齐 6 个食品（可重复）
 */
@Component
@Order(3)
public class PredefinedDietTherapyRecipeConfig implements CommandLineRunner {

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

        List<FoodTemplate> templates = Arrays.asList(
                new FoodTemplate("莲子百合粥", 5, "健脾养心，润肺安神", "晚餐或睡前2小时少量温服更佳"),
                new FoodTemplate("山药小米粥", 6, "补脾益胃，和中助运", "早餐食用更适宜，脾胃虚弱者可常食"),
                new FoodTemplate("银耳红枣羹", 5, "养阴润燥，益气养血", "秋冬干燥时节可每周2-3次"),
                new FoodTemplate("薏米赤小豆粥", 4, "健脾祛湿，利水消肿", "湿重困倦、舌苔厚腻时可食"),
                new FoodTemplate("南瓜燕麦粥", 6, "补中益气，护胃助消化", "适合体虚乏力及胃口不佳人群"),
                new FoodTemplate("姜枣桂圆茶", 8, "温中散寒，养血安神", "畏寒怕冷人群可少量温饮，阴虚火旺者慎用"),
                new FoodTemplate("枸杞菊花茶", 3, "清肝明目，缓解眼疲劳", "久坐用眼人群可日间代茶饮"),
                new FoodTemplate("陈皮山楂饮", 7, "理气和胃，消食化滞", "油腻饮食后少量温饮更佳"),
                new FoodTemplate("芡实茯苓粥", 6, "健脾固涩，渗湿宁神", "脾虚泄泻、乏力者可阶段食用"),
                new FoodTemplate("黑豆核桃粥", 8, "补肾益精，强筋健骨", "秋冬季每周2次为宜"),
                new FoodTemplate("冬瓜海带汤", 4, "清热利水，减轻浮肿", "暑湿偏重时节可常食"),
                new FoodTemplate("萝卜牛肉汤", 7, "健脾暖胃，补气养血", "气血不足、畏寒者可适量食用"),
                new FoodTemplate("玉米须茶", 3, "利水渗湿，清热通淋", "湿热内盛者可短期代茶"),
                new FoodTemplate("桑葚黑米粥", 5, "滋阴养血，乌发益肾", "熬夜后体虚者可适量食用"),
                new FoodTemplate("黄芪鸡汤", 8, "补气固表，增强体力", "体虚易感人群可周末进补"),
                new FoodTemplate("丝瓜豆腐汤", 4, "清热化痰，润燥生津", "咽干口燥时节较适宜"),
                new FoodTemplate("莲藕排骨汤", 6, "养血生津，健脾开胃", "换季时可作为家常汤品"),
                new FoodTemplate("红豆薏米饮", 4, "健脾祛湿，改善困重", "久坐少动人群可连续饮用一周"),
                new FoodTemplate("小米南枣粥", 6, "和胃安神，缓解疲劳", "晚间食用有助睡眠恢复"),
                new FoodTemplate("生姜紫苏饮", 9, "解表散寒，和胃止呕", "受凉初起时可温饮一杯")
        );

        for (SolarTerm term : terms) {
            Long existCount = entityManager.createQuery(
                            "SELECT COUNT(d) FROM DietTherapyRecipe d WHERE d.solarTerm.id = :termId", Long.class)
                    .setParameter("termId", term.getId())
                    .getSingleResult();

            if (existCount >= 6) {
                continue;
            }

            int needCount = (int) (6 - existCount);
            for (int i = 0; i < needCount; i++) {
                FoodTemplate t = templates.get(i % templates.size());
                DietTherapyRecipe recipe = new DietTherapyRecipe();
                recipe.setSolarTermId(term.getId());
                recipe.setFoodName(t.foodName());
                recipe.setPropertyLevel(t.propertyLevel());
                recipe.setEffectText(term.getTermName() + "时节建议：" + t.effectText());
                recipe.setUsageNote(t.usageNote());
                entityManager.persist(recipe);
            }
        }

        entityManager.flush();
    }

    private record FoodTemplate(String foodName, Integer propertyLevel, String effectText, String usageNote) {
    }
}
