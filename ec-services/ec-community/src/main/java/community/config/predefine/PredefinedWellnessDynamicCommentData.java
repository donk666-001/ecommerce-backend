package community.config.predefine;

import community.model.entity.WellnessDynamicComment;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(11)
public class PredefinedWellnessDynamicCommentData implements CommandLineRunner {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional
    public void run(String @NotNull ... args) {
        seedComments();
        entityManager.flush();
    }

    private void seedComments() {
        List<CommentSeed> seeds = List.of(
                new CommentSeed(1L, 3L, null, "这碗粥看起来就很舒服，适合夏天。"),
                new CommentSeed(2L, 2L, null, "坚持早睡很难，但回报真的很明显。"),
                new CommentSeed(3L, 3L, null, "散步放松心情这条我太同意了。"),
                new CommentSeed(4L, 2L, null, "我也在尽量少喝冰饮，温水更舒服。")
        );

        for (CommentSeed seed : seeds) {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(c) FROM WellnessDynamicComment c WHERE c.dynamicId = :dynamicId AND c.userId = :userId AND c.content = :content", Long.class)
                    .setParameter("dynamicId", seed.dynamicId())
                    .setParameter("userId", seed.userId())
                    .setParameter("content", seed.content())
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            WellnessDynamicComment comment = new WellnessDynamicComment();
            comment.setDynamicId(seed.dynamicId());
            comment.setUserId(seed.userId());
            comment.setParentId(seed.parentId());
            comment.setContent(seed.content());
            comment.setStatus(1);
            entityManager.persist(comment);
        }
    }

    private record CommentSeed(Long dynamicId, Long userId, Long parentId, String content) {}
}
