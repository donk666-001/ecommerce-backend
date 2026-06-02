package cn.ppsnav.ai.agent.loop;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.ai.chat.messages.Message;

import java.util.List;

/**
 * ControlledAgentLoopExecutor 执行结果。
 * finalMessages 供调用方（AiButlerAgent）发起最终流式回复。
 */
@Data
@AllArgsConstructor
public class AgentLoopResult {

    /** 是否因循环防护或降级被强制终止 */
    private boolean convergenceForced;

    /** 强制终止原因（convergenceForced = false 时为 null） */
    private String terminationReason;

    /**
     * 包含所有工具结果的最终消息列表，供最后一轮回复使用。
     * 即使 convergenceForced = true，列表也包含已获得的工具结果。
     */
    private List<Message> finalMessages;

    /** 循环结束时的状态快照 */
    private AgentLoopState state;

    /** 正常结束（模型未再请求任何 Tool） */
    public static AgentLoopResult normal(List<Message> msgs, AgentLoopState state) {
        return new AgentLoopResult(false, null, msgs, state);
    }

    /** 强制收敛（达到轮次/Token/停滞/超时/取消等限制） */
    public static AgentLoopResult forced(String reason, List<Message> msgs, AgentLoopState state) {
        return new AgentLoopResult(true, reason, msgs, state);
    }
}
