package cn.ppsnav.consult.service.impl;

import cn.ppsnav.api.ai.client.AiFeignClient;
import cn.ppsnav.api.ai.dto.AiChatRequestDTO;
import cn.ppsnav.api.ai.dto.AiChatResponseDTO;
import cn.ppsnav.api.ai.dto.AiMessageDTO;
import cn.ppsnav.api.ai.dto.AiSummaryDTO;
import cn.ppsnav.api.ai.dto.AiSummaryRequestDTO;
import cn.ppsnav.api.expert.client.ExpertFeignClient;
import cn.ppsnav.api.expert.dto.ExpertBasicDTO;
import cn.ppsnav.api.notification.client.NotificationFeignClient;
import cn.ppsnav.api.notification.dto.NotificationCreateDTO;
import cn.ppsnav.api.user.client.UserFeignClient;
import cn.ppsnav.api.user.dto.UserInfoDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.consult.mapper.ConsultSessionMapper;
import cn.ppsnav.consult.model.entity.ConsultMessage;
import cn.ppsnav.consult.model.entity.ConsultSession;
import cn.ppsnav.consult.model.enums.SessionStatus;
import cn.ppsnav.consult.model.vo.*;
import cn.ppsnav.consult.service.ConsultMessageService;
import cn.ppsnav.consult.service.ConsultSessionService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * 咨询会话 Service 实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsultSessionServiceImpl extends ServiceImpl<ConsultSessionMapper, ConsultSession>
        implements ConsultSessionService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** AI 预问诊系统提示词（限制简洁回复，不超过 200 字） */
    private static final String CHAT_SYSTEM =
            "你是一位专业的中医健康助手，协助执业医师进行前期预问诊。" +
            "友善、专业地收集患者症状信息，不给出具体治疗方案。" +
            "遇到紧急情况提醒立刻就医。回复简洁，不超过 200 字。";

    private final ConsultMessageService consultMessageService;
    private final ExpertFeignClient expertFeignClient;
    private final AiFeignClient aiFeignClient;
    private final NotificationFeignClient notificationFeignClient;
    private final UserFeignClient userFeignClient;

    /** 字段注入避免与 WebSocket 基础设施循环初始化 */
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // ===== DeepSeek 直连配置（流式流水线） =====
    @Value("${deepseek.base-url:https://api.deepseek.com}")
    private String deepSeekBaseUrl;

    @Value("${deepseek.api-key:sk-placeholder}")
    private String deepSeekApiKey;

    @Value("${deepseek.model:deepseek-chat}")
    private String deepSeekModel;

    /** 专用 HttpClient（@PostConstruct 初始化，避免模型请求无限等待） */
    @Value("${deepseek.connect-timeout-ms:3000}")
    private long deepSeekConnectTimeoutMs;

    @Value("${deepseek.request-timeout-ms:20000}")
    private long deepSeekRequestTimeoutMs;

    private HttpClient deepSeekClient;
    private URI deepSeekChatUri;

    @PostConstruct
    public void initDeepSeekClient() {
        this.deepSeekClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(500, deepSeekConnectTimeoutMs)))
                .build();
        this.deepSeekChatUri = URI.create(deepSeekBaseUrl.replaceAll("/+$", "") + "/v1/chat/completions");
    }

    // ===== 公开业务方法 =====

    @Override
    @Transactional
    public SessionVO getOrCreateSession(Long userId, Long expertId) {
        ConsultSession session = findLatestSession(userId, expertId);
        ExpertBasicDTO expert = loadExpertOrThrow(expertId);

        if (session == null) {
            if (!"APPROVED".equals(expert.getStatus())) {
                throw new BusinessException(400, "该专家当前不可接诊");
            }
            session = new ConsultSession();
            session.setUserId(userId);
            session.setExpertId(expertId);
            session.setStatus(SessionStatus.AI_CHATTING);
            session.setLastMessageAt(LocalDateTime.now());
            try {
                save(session);
            } catch (DuplicateKeyException e) {
                session = findLatestSession(userId, expertId);
                if (session == null) {
                    throw e;
                }
            }

            ConsultMessage welcome = buildMsg(session.getId(), "ai", null, "text",
                    "您好，我是 " + expertDisplayName(expert) + " 医生的智能助手。先帮您做一个简短的预问诊，" +
                    "方便医生更高效为您解答。请问您主要想咨询哪方面的不适？");
            consultMessageService.save(welcome);

            return buildSessionVO(session, expert, List.of(welcome));
        }

        List<ConsultMessage> history = consultMessageService.getHistory(session.getId(), null, 50);
        return buildSessionVO(session, expert, history);
    }

    @Override
    public List<SessionListItemVO> listSessions(Long userId, String status, int page, int pageSize) {
        LambdaQueryWrapper<ConsultSession> wrapper = new LambdaQueryWrapper<ConsultSession>()
                .eq(ConsultSession::getUserId, userId)
                .orderByDesc(ConsultSession::getLastMessageAt)
                .last("LIMIT " + pageSize + " OFFSET " + ((page - 1) * pageSize));
        if (status != null && !status.isEmpty()) {
            wrapper.eq(ConsultSession::getStatus, SessionStatus.valueOf(status));
        }

        return list(wrapper).stream().map(s -> {
            SessionListItemVO vo = new SessionListItemVO();
            vo.setSessionId(s.getId());
            vo.setStatus(s.getStatus().name());
            vo.setLastMessageAt(s.getLastMessageAt());
            try {
                ExpertBasicDTO expert = expertFeignClient.getExpertById(s.getExpertId()).getData();
                if (expert != null) vo.setExpert(toExpertInfoVO(expert));
            } catch (Exception e) {
                log.warn("拉取专家信息失败 expertId={}", s.getExpertId());
            }
            List<ConsultMessage> last = consultMessageService.getHistory(s.getId(), null, 1);
            if (!last.isEmpty()) vo.setLastMessage(last.get(0).getContent());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Map<String, Object> processMessage(Long sessionId, Long userId, String content) {
        ConsultSession session = getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new RuntimeException("会话不存在或无权操作");
        }

        ConsultMessage userMsg = buildMsg(sessionId, "user", userId, "text", content);
        consultMessageService.save(userMsg);
        refreshLastMessageAt(session, userMsg.getCreatedAt());

        // 推送用户消息（多端同步，包括专家端实时收到）
        pushFrame("consult.user_message", sessionId, Map.of("message", toMessageVO(userMsg)));

        // 仅 AI 预问诊阶段（AI_CHATTING）才调用 AI 回复；
        // 转人工后（HUMAN_PENDING / HUMAN_CHATTING）直接返回，由专家负责回复
        if (session.getStatus() == SessionStatus.AI_CHATTING) {
            List<ConsultMessage> history = consultMessageService.getHistory(sessionId, null, 20);
            List<AiMessageDTO> contextMessages = history.stream()
                    .filter(m -> ("user".equals(m.getSenderType()) || "ai".equals(m.getSenderType()))
                            && "text".equals(m.getContentType()))
                    .map(m -> new AiMessageDTO()
                            .setRole("user".equals(m.getSenderType()) ? "user" : "assistant")
                            .setContent(m.getContent()))
                    .collect(Collectors.toList());

            // 立即推送"AI 思考中"帧，让前端即时显示占位符
            pushFrame("consult.ai_thinking", sessionId, Map.of());

            // 在后台线程中流式调用 DeepSeek，避免阻塞 STOMP 处理线程
            final Long sid = sessionId;
            CompletableFuture.runAsync(() -> streamAiReply(sid, contextMessages));
        }

        return Map.of("messageId", userMsg.getId(), "createdAt", userMsg.getCreatedAt(),
                "aiReplyPending", session.getStatus() == SessionStatus.AI_CHATTING);
    }

    @Override
    @Transactional
    public Map<String, Object> transferToHuman(Long sessionId, Long userId) {
        ConsultSession session = getById(sessionId);
        if (session == null || !session.getUserId().equals(userId)) {
            throw new RuntimeException("会话不存在或无权操作");
        }
        if (session.getStatus() != SessionStatus.AI_CHATTING) {
            throw new RuntimeException("当前状态不允许转人工");
        }

        List<ConsultMessage> history = consultMessageService.getHistory(sessionId, null, 100);
        List<AiMessageDTO> aiMessages = history.stream()
                .filter(m -> ("user".equals(m.getSenderType()) || "ai".equals(m.getSenderType()))
                        && "text".equals(m.getContentType()))
                .map(m -> new AiMessageDTO()
                        .setRole("user".equals(m.getSenderType()) ? "user" : "assistant")
                        .setContent(m.getContent()))
                .collect(Collectors.toList());

        // 原子状态更新：仅当状态仍为 AI_CHATTING 时才转为 HUMAN_PENDING，防止并发重复转人工
        boolean updated = update(new LambdaUpdateWrapper<ConsultSession>()
                .eq(ConsultSession::getId, sessionId)
                .eq(ConsultSession::getStatus, SessionStatus.AI_CHATTING)
                .set(ConsultSession::getStatus, SessionStatus.HUMAN_PENDING));
        if (!updated) {
            throw new RuntimeException("会话状态已变更，请刷新后重试");
        }

        Map<String, Object> transferredPayload = new HashMap<>();
        transferredPayload.put("status", "HUMAN_PENDING");
        transferredPayload.put("summary", null);
        pushFrame("consult.transferred", sessionId, transferredPayload);

        runAfterCommitAsync(() -> {
            notifyExpertQueue(sessionId, session.getExpertId());
            generateAndPublishSummary(sessionId, session.getExpertId(), aiMessages);
        });

        return transferredPayload;
    }

    @Override
    @Transactional
    public void closeSession(Long sessionId, Long userId) {
        ConsultSession session = getById(sessionId);
        if (session == null) throw new RuntimeException("会话不存在");

        session.setStatus(SessionStatus.CLOSED);
        session.setClosedBy("user");
        session.setClosedAt(LocalDateTime.now());
        updateById(session);

        pushFrame("consult.closed", sessionId, Map.of("closedBy", "user"));
    }

    @Override
    public List<ExpertQueueItemVO> listExpertQueue(List<Long> expertIds, String status, int page, int pageSize) {
        if (expertIds == null || expertIds.isEmpty()) {
            return List.of();
        }
        LambdaQueryWrapper<ConsultSession> wrapper = new LambdaQueryWrapper<ConsultSession>()
                .in(ConsultSession::getExpertId, expertIds)
                .eq(ConsultSession::getStatus, SessionStatus.valueOf(status))
                .orderByDesc(ConsultSession::getLastMessageAt)
                .last("LIMIT " + pageSize + " OFFSET " + ((page - 1) * pageSize));

        return list(wrapper).stream().map(s -> {
            ExpertQueueItemVO vo = new ExpertQueueItemVO();
            vo.setSessionId(s.getId());
            vo.setStatus(s.getStatus().name());
            vo.setUserId(s.getUserId());
            try {
                UserInfoDTO user = userFeignClient.getUserById(s.getUserId()).getData();
                if (user != null) {
                    vo.setUserNickname(user.getNickname());
                    vo.setUserGender(user.getGender());
                }
            } catch (Exception e) {
                log.warn("拉取用户昵称失败 userId={}", s.getUserId());
            }
            // 取最新一条普通文本消息（排除 ai_summary 和 system_event，避免卡片预览显示 JSON）
            LambdaQueryWrapper<ConsultMessage> lastMsgWrapper = new LambdaQueryWrapper<ConsultMessage>()
                    .eq(ConsultMessage::getSessionId, s.getId())
                    .notIn(ConsultMessage::getContentType, "ai_summary", "system_event")
                    .orderByDesc(ConsultMessage::getId)
                    .last("LIMIT 1");
            ConsultMessage lastMsg = consultMessageService.getOne(lastMsgWrapper);
            if (lastMsg != null) {
                vo.setLastMessage(lastMsg.getContent());
                vo.setLastMessageAt(lastMsg.getCreatedAt());
            }
            // 无论待接诊还是咨询中，AI 小结都应返回给专家
            vo.setAiSummary(s.getAiSummary());
            return vo;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Map<String, Object> expertReply(Long sessionId, List<Long> expertIds, String content) {
        ConsultSession session = getById(sessionId);
        if (session == null || expertIds == null || !expertIds.contains(session.getExpertId())) {
            throw new RuntimeException("会话不存在或无权操作");
        }
        if (session.getStatus() == SessionStatus.AI_CHATTING
                || session.getStatus() == SessionStatus.CLOSED) {
            throw new RuntimeException("当前会话状态不允许专家回复");
        }
        // 首次回复：HUMAN_PENDING → HUMAN_CHATTING，推送专家接入事件
        if (session.getStatus() == SessionStatus.HUMAN_PENDING) {
            session.setStatus(SessionStatus.HUMAN_CHATTING);
            updateById(session);
            pushFrame("consult.expert_joined", sessionId, Map.of("status", "HUMAN_CHATTING"));
        }
        ConsultMessage msg = buildMsg(sessionId, "expert", session.getExpertId(), "text", content);
        consultMessageService.save(msg);
        refreshLastMessageAt(session, msg.getCreatedAt());
        pushFrame("consult.expert_message", sessionId, Map.of("message", toMessageVO(msg)));
        return Map.of(
                "messageId", msg.getId(),
                "createdAt", msg.getCreatedAt(),
                "status", session.getStatus().name()
        );
    }

    // ===== 流式 AI 回复 =====

    /**
     * 异步流式调用 DeepSeek，逐 token 通过 STOMP 推送给前端。
     * 全部 token 收齐后保存完整消息并推送 consult.ai_done。
     */
    private void streamAiReply(Long sessionId, List<AiMessageDTO> contextMessages) {
        StringBuilder fullContent = new StringBuilder();

        try {
            // 构造消息列表
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", CHAT_SYSTEM));
            for (AiMessageDTO m : contextMessages) {
                messages.add(Map.of("role", m.getRole(), "content", m.getContent()));
            }

            Map<String, Object> body = Map.of(
                    "model", deepSeekModel,
                    "messages", messages,
                    "temperature", 0.7,
                    "max_tokens", 320,
                    "stream", true
            );

            // 流式读取 SSE 响应，每个 delta token 立即推送
            if (hasUsableDeepSeekKey()) {
                HttpRequest request = HttpRequest.newBuilder(deepSeekChatUri)
                        .timeout(Duration.ofMillis(Math.max(1000, deepSeekRequestTimeoutMs)))
                        .header("Authorization", "Bearer " + deepSeekApiKey)
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                OBJECT_MAPPER.writeValueAsString(body),
                                StandardCharsets.UTF_8))
                        .build();

                HttpResponse<InputStream> response = deepSeekClient.send(
                        request,
                        HttpResponse.BodyHandlers.ofInputStream());

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException("DeepSeek response status=" + response.statusCode());
                }

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (!line.startsWith("data: ")) continue;
                        String data = line.substring(6).trim();
                        if ("[DONE]".equals(data)) break;
                        String chunk = extractDeltaContent(data);
                        if (chunk != null && !chunk.isEmpty()) {
                            fullContent.append(chunk);
                            pushFrame("consult.ai_chunk", sessionId, Map.of("chunk", chunk));
                        }
                    }
                }
            } else {
                fullContent.append(callAiServiceReply(sessionId, contextMessages));
            }

        } catch (Exception e) {
            log.error("DeepSeek 流式调用失败 sessionId={}", sessionId, e);
            if (fullContent.isEmpty()) {
                fullContent.append("AI 服务暂时不可用，请稍后重试或转接人工医生。");
            }
        }

        // 保存完整 AI 消息
        ConsultSession current = getById(sessionId);
        if (current == null || current.getStatus() != SessionStatus.AI_CHATTING) {
            log.info("Skip AI reply publish because session status changed. sessionId={}, status={}",
                    sessionId, current != null ? current.getStatus() : null);
            return;
        }

        ConsultMessage aiMsg = buildMsg(sessionId, "ai", null, "text", fullContent.toString());
        consultMessageService.save(aiMsg);

        // 更新会话最后消息时间
        getBaseMapper().update(null, new LambdaUpdateWrapper<ConsultSession>()
                .eq(ConsultSession::getId, sessionId)
                .set(ConsultSession::getLastMessageAt, aiMsg.getCreatedAt()));

        // 推送 done 帧（含完整消息，供前端替换流式占位符）
        pushFrame("consult.ai_done", sessionId, Map.of("message", toMessageVO(aiMsg)));
    }

    /**
     * 从 DeepSeek SSE 数据行中提取 delta.content 文本
     */
    @SuppressWarnings("unchecked")
    private String extractDeltaContent(String json) {
        try {
            Map<?, ?> root = OBJECT_MAPPER.readValue(json, Map.class);
            List<?> choices = (List<?>) root.get("choices");
            if (choices == null || choices.isEmpty()) return null;
            Map<?, ?> delta = (Map<?, ?>) ((Map<?, ?>) choices.get(0)).get("delta");
            if (delta == null) return null;
            return (String) delta.get("content");
        } catch (Exception e) {
            return null;
        }
    }

    // ===== 私有工具方法 =====

    private boolean hasUsableDeepSeekKey() {
        return deepSeekApiKey != null
                && !deepSeekApiKey.isBlank()
                && !deepSeekApiKey.toLowerCase().contains("placeholder");
    }

    private String callAiServiceReply(Long sessionId, List<AiMessageDTO> contextMessages) {
        Result<AiChatResponseDTO> result = aiFeignClient.chat(
                new AiChatRequestDTO()
                        .setSessionId(sessionId)
                        .setMessages(contextMessages)
        );
        if (result == null || !result.isSuccess() || result.getData() == null
                || result.getData().getContent() == null
                || result.getData().getContent().isBlank()) {
            throw new IllegalStateException("ec-ai chat returned empty response");
        }
        return result.getData().getContent();
    }

    private SessionVO buildSessionVO(ConsultSession session, ExpertBasicDTO expert,
            List<ConsultMessage> messages) {
        SessionVO vo = new SessionVO();
        vo.setSessionId(session.getId());
        vo.setStatus(session.getStatus().name());
        vo.setExpert(toExpertInfoVO(expert));
        vo.setAiSummary(session.getAiSummary());
        vo.setMessages(messages.stream().map(this::toMessageVO).collect(Collectors.toList()));
        return vo;
    }

    private ExpertInfoVO toExpertInfoVO(ExpertBasicDTO expert) {
        ExpertInfoVO vo = new ExpertInfoVO();
        vo.setId(expert.getId());
        vo.setName(expertDisplayName(expert));
        vo.setAvatar(expert.getAvatar());
        vo.setRoleLabel(roleLabel(expert.getRoleType()));
        return vo;
    }

    private String expertDisplayName(ExpertBasicDTO expert) {
        if (expert == null) return "名医专家";
        return blankToDefault(expert.getRealName(), "名医专家");
    }

    private MessageVO toMessageVO(ConsultMessage m) {
        MessageVO vo = new MessageVO();
        vo.setId(m.getId());
        vo.setSenderType(m.getSenderType());
        vo.setContentType(m.getContentType());
        vo.setContent(m.getContent());
        vo.setCreatedAt(m.getCreatedAt());
        return vo;
    }

    private ConsultMessage buildMsg(Long sessionId, String senderType, Long senderId,
            String contentType, String content) {
        ConsultMessage msg = new ConsultMessage();
        msg.setSessionId(sessionId);
        msg.setSenderType(senderType);
        msg.setSenderId(senderId);
        msg.setContentType(contentType);
        msg.setContent(content);
        // MyBatis Plus save() 不触发 JPA @CreationTimestamp，手动赋值
        msg.setCreatedAt(LocalDateTime.now());
        return msg;
    }

    private void refreshLastMessageAt(ConsultSession session, LocalDateTime at) {
        session.setLastMessageAt(at != null ? at : LocalDateTime.now());
        updateById(session);
    }

    private void pushFrame(String event, Long sessionId, Object data) {
        messagingTemplate.convertAndSend("/topic/session." + sessionId,
                new StompMessageFrame(event, sessionId, data, LocalDateTime.now().toString()));
    }

    private ConsultSession findLatestSession(Long userId, Long expertId) {
        return list(new LambdaQueryWrapper<ConsultSession>()
                .eq(ConsultSession::getUserId, userId)
                .eq(ConsultSession::getExpertId, expertId)
                .orderByDesc(ConsultSession::getLastMessageAt)
                .orderByDesc(ConsultSession::getId)
                .last("LIMIT 1"))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private ExpertBasicDTO loadExpertOrThrow(Long expertId) {
        if (expertId == null) {
            throw new BusinessException(400, "请选择咨询专家");
        }
        try {
            Result<ExpertBasicDTO> result = expertFeignClient.getExpertById(expertId);
            if (result == null) {
                throw new BusinessException(503, "专家服务暂时不可用，请稍后重试");
            }
            if (!result.isSuccess()) {
                throw new BusinessException(result.getCode(), blankToDefault(result.getMessage(), "专家信息查询失败"));
            }
            ExpertBasicDTO expert = result.getData();
            if (expert == null) {
                throw new BusinessException(404, "专家不存在");
            }
            return expert;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("查询专家信息失败 expertId={}", expertId, e);
            throw new BusinessException(503, "专家服务暂时不可用，请稍后重试");
        }
    }

    private void runAfterCommitAsync(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    CompletableFuture.runAsync(task);
                }
            });
            return;
        }
        CompletableFuture.runAsync(task);
    }

    private void notifyExpertQueue(Long sessionId, Long expertId) {
        try {
            ExpertBasicDTO expert = expertFeignClient.getExpertById(expertId).getData();
            if (expert != null && expert.getUserId() != null) {
                notificationFeignClient.createNotification(new NotificationCreateDTO()
                        .setUserId(expert.getUserId())
                        .setType("consult.transfer_request")
                        .setTitle("新的转人工请求")
                        .setBody("用户发起转人工咨询，请及时接入")
                        .setPayload(Map.of("sessionId", sessionId)));
                messagingTemplate.convertAndSend(
                        "/topic/expert.user." + expert.getUserId(),
                        new StompMessageFrame("consult.queue_updated", sessionId,
                                Map.of("sessionId", sessionId), LocalDateTime.now().toString()));
            }
        } catch (Exception e) {
            log.warn("通知专家失败 sessionId={}", sessionId, e);
        }
    }

    private void generateAndPublishSummary(Long sessionId, Long expertId, List<AiMessageDTO> aiMessages) {
        try {
            AiSummaryDTO summaryDTO = aiFeignClient.generateSummary(
                    new AiSummaryRequestDTO().setSessionId(sessionId).setMessages(aiMessages)
            ).getData();
            AiSummary aiSummary = toAiSummary(summaryDTO);
            persistAiSummary(sessionId, aiSummary);

            pushFrame("consult.summary_updated", sessionId, Map.of("summary", aiSummary));

            try {
                ExpertBasicDTO expert = expertFeignClient.getExpertById(expertId).getData();
                if (expert != null && expert.getUserId() != null) {
                    messagingTemplate.convertAndSend(
                            "/topic/expert.user." + expert.getUserId(),
                            new StompMessageFrame("consult.queue_updated", sessionId,
                                    Map.of("sessionId", sessionId), LocalDateTime.now().toString()));
                }
            } catch (Exception e) {
                log.warn("AI 小结生成后通知专家刷新队列失败 sessionId={}", sessionId, e);
            }
        } catch (Exception e) {
            log.warn("AI 小结异步生成失败 sessionId={}，会话已进入待接诊队列", sessionId, e);
        }
    }

    private void persistAiSummary(Long sessionId, AiSummary aiSummary) {
        ConsultSession aiSummaryUpdate = new ConsultSession();
        aiSummaryUpdate.setId(sessionId);
        aiSummaryUpdate.setStatus(null);
        aiSummaryUpdate.setAiSummary(aiSummary);
        updateById(aiSummaryUpdate);

        try {
            String json = OBJECT_MAPPER.writeValueAsString(aiSummary);
            consultMessageService.save(buildMsg(sessionId, "ai", null, "ai_summary", json));
        } catch (Exception e) {
            log.warn("AI 小结 JSON 序列化失败", e);
        }
    }

    private AiSummary toAiSummary(AiSummaryDTO dto) {
        AiSummary s = new AiSummary();
        if (dto == null) {
            s.setMainComplaint("待医生进一步确认");
            s.setCourseOfDisease("未提及");
            s.setSymptoms(List.of());
            s.setTrigger("未提及");
            s.setRiskLevel("low");
            s.setSuggestionDirection("建议由医生进一步问诊");
            return s;
        }
        s.setMainComplaint(blankToDefault(dto.getMainComplaint(), "待医生进一步确认"));
        s.setCourseOfDisease(blankToDefault(dto.getCourseOfDisease(), "未提及"));
        s.setSymptoms(dto.getSymptoms() != null ? dto.getSymptoms() : List.of());
        s.setTrigger(blankToDefault(dto.getTrigger(), "未提及"));
        s.setRiskLevel(blankToDefault(dto.getRiskLevel(), "low"));
        s.setSuggestionDirection(blankToDefault(dto.getSuggestionDirection(), "建议由医生进一步问诊"));
        return s;
    }

    private String blankToDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String roleLabel(String roleType) {
        if (roleType == null) return "";
        return switch (roleType) {
            case "DOCTOR" -> "执业医师";
            case "NUTRITIONIST" -> "注册营养师";
            case "REHAB" -> "康复治疗师";
            case "GURU" -> "养生达人";
            default -> roleType;
        };
    }
}
