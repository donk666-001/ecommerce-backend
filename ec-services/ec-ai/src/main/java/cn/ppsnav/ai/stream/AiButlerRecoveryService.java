package cn.ppsnav.ai.stream;

import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * AI 管家请求恢复服务。
 * 应用启动时将遗留 RUNNING 状态的请求标记为 INTERRUPTED，
 * 并补写 message.interrupted SSE 事件，供前端重连时感知中断。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiButlerRecoveryService implements ApplicationRunner {

    private final AiButlerRequestMapper requestMapper;
    private final SseEventPublisher sseEventPublisher;

    @Override
    public void run(ApplicationArguments args) {
        recoverStaleRunningRequests();
    }

    /**
     * 将所有遗留 RUNNING 请求标记为 INTERRUPTED 并补写中断事件。
     */
    private void recoverStaleRunningRequests() {
        List<AiButlerRequest> runningList = requestMapper.selectAllRunning();
        if (runningList.isEmpty()) {
            log.info("[Recovery] 无需恢复，未发现 RUNNING 遗留请求");
            return;
        }

        log.warn("[Recovery] 发现 {} 个 RUNNING 遗留请求，开始恢复", runningList.size());

        for (AiButlerRequest req : runningList) {
            try {
                // 更新状态为 INTERRUPTED
                requestMapper.update(new LambdaUpdateWrapper<AiButlerRequest>()
                        .eq(AiButlerRequest::getRequestId, req.getRequestId())
                        .eq(AiButlerRequest::getStatus, "RUNNING")
                        .set(AiButlerRequest::getStatus, "INTERRUPTED"));

                // 补写 message.interrupted 事件（供重连时重放）
                sseEventPublisher.publishEvent(
                        req.getRequestId(),
                        "message.interrupted",
                        Map.of(
                                "requestId", req.getRequestId(),
                                "reason", "服务重启，生成被中断",
                                "recoverable", true
                        ));

                log.info("[Recovery] 已恢复请求 requestId={}", req.getRequestId());
            } catch (Exception e) {
                log.error("[Recovery] 恢复请求失败 requestId={}", req.getRequestId(), e);
            }
        }
    }
}
