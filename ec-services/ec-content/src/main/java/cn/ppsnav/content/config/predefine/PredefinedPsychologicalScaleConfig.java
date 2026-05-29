package cn.ppsnav.content.config.predefine;

import cn.ppsnav.content.model.entity.PsychologicalScale;
import cn.ppsnav.content.model.entity.PsychologicalScaleOption;
import cn.ppsnav.content.model.entity.PsychologicalScaleQuestion;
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
public class PredefinedPsychologicalScaleConfig implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        createScaleIfAbsent("SAS", "焦虑自评量表", "用于评估个体焦虑水平。", 20, 20, 80);
        createScaleIfAbsent("SDS", "抑郁自评量表", "用于评估个体抑郁水平。", 20, 20, 80);
        createScaleIfAbsent("PSS", "压力知觉量表", "用于评估个体压力知觉水平。", 14, 0, 56);
        createScaleIfAbsent("CONSTITUTION", "体质测试", "用于评估中医体质倾向。", 24, 0, 100);
        entityManager.flush();
    }

    private void createScaleIfAbsent(String code, String name, String desc, int questionCount, int min, int max) {
        Long count = entityManager.createQuery("SELECT COUNT(s) FROM PsychologicalScale s WHERE s.scaleCode = :code", Long.class)
                .setParameter("code", code)
                .getSingleResult();
        if (count != null && count > 0) {
            return;
        }

        PsychologicalScale scale = new PsychologicalScale();
        scale.setScaleCode(code);
        scale.setScaleName(name);
        scale.setScaleDesc(desc);
        scale.setQuestionCount(questionCount);
        scale.setTotalScoreMin(min);
        scale.setTotalScoreMax(max);
        scale.setStatus(1);
        entityManager.persist(scale);
        entityManager.flush();

        if ("CONSTITUTION".equals(code)) {
            return;
        }

        List<QuestionSeed> seeds = switch (code) {
            case "SAS" -> sasSeeds();
            case "SDS" -> sdsSeeds();
            case "PSS" -> pssSeeds();
            default -> List.of();
        };

        for (QuestionSeed seed : seeds) {
            PsychologicalScaleQuestion q = new PsychologicalScaleQuestion();
            q.setScaleId(scale.getId());
            q.setQuestionNo(seed.no());
            q.setQuestionText(seed.text());
            q.setReverseScore(seed.reverseScore());
            q.setSortOrder(seed.sortOrder());
            q.setStatus(1);
            entityManager.persist(q);
            persistOptions(q.getId(), code);
        }
    }

    private void persistOptions(Long questionId, String code) {
        String[][] options = "PSS".equals(code)
                ? new String[][]{{"A", "从不", "0"}, {"B", "偶尔", "1"}, {"C", "有时", "2"}, {"D", "经常", "3"}, {"E", "总是", "4"}}
                : new String[][]{{"A", "从不", "1"}, {"B", "很少", "2"}, {"C", "有时", "3"}, {"D", "经常", "4"}};
        int sort = 1;
        for (String[] opt : options) {
            PsychologicalScaleOption o = new PsychologicalScaleOption();
            o.setQuestionId(questionId);
            o.setOptionCode(opt[0]);
            o.setOptionText(opt[1]);
            o.setScoreValue(Integer.parseInt(opt[2]));
            o.setSortOrder(sort++);
            entityManager.persist(o);
        }
    }

    private List<QuestionSeed> sasSeeds() {
        return List.of(
                new QuestionSeed("Q01", "我觉得比平常容易紧张和着急。", 0, 1),
                new QuestionSeed("Q02", "我无缘无故地感到害怕。", 0, 2),
                new QuestionSeed("Q03", "我容易心烦意乱或感到恐慌。", 0, 3),
                new QuestionSeed("Q04", "我觉得一切都很好，不会出现不安。", 1, 4),
                new QuestionSeed("Q05", "我容易感到坐立不安。", 0, 5),
                new QuestionSeed("Q06", "我睡眠比较好，不容易失眠。", 1, 6),
                new QuestionSeed("Q07", "我容易因为小事而感到焦虑。", 0, 7),
                new QuestionSeed("Q08", "我觉得自己很放松。", 1, 8),
                new QuestionSeed("Q09", "我会因为担心未来而烦恼。", 0, 9),
                new QuestionSeed("Q10", "我觉得自己很平静。", 1, 10),
                new QuestionSeed("Q11", "我容易感到不安。", 0, 11),
                new QuestionSeed("Q12", "我能轻松放松下来。", 1, 12),
                new QuestionSeed("Q13", "我经常觉得心跳加快。", 0, 13),
                new QuestionSeed("Q14", "我精神状态良好。", 1, 14),
                new QuestionSeed("Q15", "我常常感到紧张。", 0, 15),
                new QuestionSeed("Q16", "我很少感到焦虑。", 1, 16),
                new QuestionSeed("Q17", "我容易对事情过分担忧。", 0, 17),
                new QuestionSeed("Q18", "我一般都能保持镇定。", 1, 18),
                new QuestionSeed("Q19", "我觉得自己常常处于紧绷状态。", 0, 19),
                new QuestionSeed("Q20", "我能轻松应对压力。", 1, 20)
        );
    }

    private List<QuestionSeed> sdsSeeds() {
        return List.of(
                new QuestionSeed("Q01", "我感到心情郁闷。", 0, 1),
                new QuestionSeed("Q02", "我清晨起来仍然感到精神不错。", 1, 2),
                new QuestionSeed("Q03", "我经常哭泣或想哭。", 0, 3),
                new QuestionSeed("Q04", "我晚上睡得很好。", 1, 4),
                new QuestionSeed("Q05", "我感到比平时更容易疲劳。", 0, 5),
                new QuestionSeed("Q06", "我喜欢与人接触。", 1, 6),
                new QuestionSeed("Q07", "我觉得生活没有什么意思。", 0, 7),
                new QuestionSeed("Q08", "我的食欲正常。", 1, 8),
                new QuestionSeed("Q09", "我感到胸闷或烦躁。", 0, 9),
                new QuestionSeed("Q10", "我对未来仍抱有希望。", 1, 10),
                new QuestionSeed("Q11", "我比平常更容易生气。", 0, 11),
                new QuestionSeed("Q12", "我能专心做事。", 1, 12),
                new QuestionSeed("Q13", "我觉得别人不理解我。", 0, 13),
                new QuestionSeed("Q14", "我生活中仍有乐趣。", 1, 14),
                new QuestionSeed("Q15", "我经常觉得自己没有价值。", 0, 15),
                new QuestionSeed("Q16", "我能轻松入睡。", 1, 16),
                new QuestionSeed("Q17", "我感到孤独。", 0, 17),
                new QuestionSeed("Q18", "我仍然对未来有期待。", 1, 18),
                new QuestionSeed("Q19", "我经常想到不好的事情。", 0, 19),
                new QuestionSeed("Q20", "我觉得自己会慢慢好起来。", 1, 20)
        );
    }

    private List<QuestionSeed> pssSeeds() {
        return List.of(
                new QuestionSeed("Q01", "在过去一个月里，你有多频繁感到因意外而烦恼？", 0, 1),
                new QuestionSeed("Q02", "在过去一个月里，你有多频繁感到无法控制重要事情？", 0, 2),
                new QuestionSeed("Q03", "在过去一个月里，你有多频繁感到紧张或压力大？", 0, 3),
                new QuestionSeed("Q04", "在过去一个月里，你有多频繁感到对自己的处理能力有信心？", 1, 4),
                new QuestionSeed("Q05", "在过去一个月里，你有多频繁觉得事情发展得顺利？", 1, 5),
                new QuestionSeed("Q06", "在过去一个月里，你有多频繁发现自己不能应对所有事情？", 0, 6),
                new QuestionSeed("Q07", "在过去一个月里，你有多频繁能够控制生活中的烦恼？", 1, 7),
                new QuestionSeed("Q08", "在过去一个月里，你有多频繁觉得自己处于压力之下？", 0, 8),
                new QuestionSeed("Q09", "在过去一个月里，你有多频繁感到事情堆积太多？", 0, 9),
                new QuestionSeed("Q10", "在过去一个月里，你有多频繁觉得自己掌控得很好？", 1, 10),
                new QuestionSeed("Q11", "在过去一个月里，你有多频繁感到生气因为事情超出掌控？", 0, 11),
                new QuestionSeed("Q12", "在过去一个月里，你有多频繁觉得困难很容易被克服？", 1, 12),
                new QuestionSeed("Q13", "在过去一个月里，你有多频繁觉得无法处理必须做的事情？", 0, 13),
                new QuestionSeed("Q14", "在过去一个月里，你有多频繁觉得自己能掌控烦恼？", 1, 14)
        );
    }

    private record QuestionSeed(String no, String text, Integer reverseScore, Integer sortOrder) {
    }
}
