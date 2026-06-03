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
                new CommentSeed(1L, 1L, null, "这篇内容太实用了，我准备试试温水早餐。"),
                new CommentSeed(1L, 2L, null, "饭后散步这个习惯很好，我也想坚持。"),
                new CommentSeed(2L, 3L, null, "早睡真的不容易，但效果确实明显。"),
                new CommentSeed(3L, 1L, null, "温和饮食这条很适合夏天，收藏了。"),
                new CommentSeed(4L, 2L, null, "泡脚对我这种手脚凉的人太有帮助了。"),
                new CommentSeed(5L, 3L, null, "三分钟呼吸法真的能稳住情绪。")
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
