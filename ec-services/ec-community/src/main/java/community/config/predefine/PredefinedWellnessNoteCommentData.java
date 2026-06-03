package community.config.predefine;

import community.model.entity.WellnessNoteComment;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Order(10)
public class PredefinedWellnessNoteCommentData implements CommandLineRunner {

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
                new CommentSeed(1L, 2L, null, "这篇文章很实用，我也准备试试这个清润汤。"),
                new CommentSeed(1L, 3L, null, "早睡真的很重要，最近也在调整作息。"),
                new CommentSeed(5L, 2L, null, "节气建议写得很详细，收藏了。"),
                new CommentSeed(6L, 3L, null, "泡脚这个方法我也很喜欢，确实放松。")
        );

        for (CommentSeed seed : seeds) {
            Long count = entityManager.createQuery(
                            "SELECT COUNT(c) FROM WellnessNoteComment c WHERE c.noteId = :noteId AND c.userId = :userId AND c.content = :content", Long.class)
                    .setParameter("noteId", seed.noteId())
                    .setParameter("userId", seed.userId())
                    .setParameter("content", seed.content())
                    .getSingleResult();
            if (count != null && count > 0) {
                continue;
            }

            WellnessNoteComment comment = new WellnessNoteComment();
            comment.setNoteId(seed.noteId());
            comment.setUserId(seed.userId());
            comment.setParentId(seed.parentId());
            comment.setContent(seed.content());
            comment.setStatus(1);
            entityManager.persist(comment);
        }
    }

    private record CommentSeed(Long noteId, Long userId, Long parentId, String content) {}
}
