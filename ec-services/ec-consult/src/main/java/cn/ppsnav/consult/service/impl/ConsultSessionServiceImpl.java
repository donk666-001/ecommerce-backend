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
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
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

    private final ConsultMessageService consultMessageService;
    private final ExpertFeignClient expertFeignClient;
    private final AiFeignClient aiFeignClient;
    private final NotificationFeignClient notificationFeignClient;
    private final UserFeignClient userFeignClient;

    /** 字段注入避免与 WebSocket 基础设施循环初始化 */
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    // ===== 公开业务方法 =====

    @Override
    @Transactional
    public SessionVO getOrCreateSession(Long userId, Long expertId) {
        LambdaQueryWrapper<ConsultSession> wrapper = new LambdaQueryWrapper<ConsultSession>()
                .eq(ConsultSession::getUserId, userId)
                .eq(ConsultSession::getExpertId, expertId);
        ConsultSession session = getOne(wrapper);

        ExpertBasicDTO expert = expertFeignClient.getExpertById(expertId).getData();
        if (expert == null) throw new RuntimeException("专家不存在");

        if (session == null) {
            if (!"APPROVED".equals(expert.getStatus())) {
                throw new RuntimeException("该专家当前不可接诊");
            }
            session = new ConsultSession();
            session.setUserId(userId);
            session.setExpertId(expertId);
            session.setStatus(SessionStatus.AI_CHATTING);
            session.setLastMessageAt(LocalDateTime.now());
            save(session);

            ConsultMessage welcome = buildMsg(session.getId(), "ai", null, "text",
                    "您好，我是 " + expert.getRealName() + " 医生的智能助手。先帮您做一个简短的预问诊，" +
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
            try {
                List<ConsultMessage> history = consultMessageService.getHistory(sessionId, null, 20);
                List<AiMessageDTO> aiMessages = history.stream()
                        .filter(m -> ("user".equals(m.getSenderType()) || "ai".equals(m.getSenderType()))
                                && "text".equals(m.getContentType()))
                        .map(m -> new AiMessageDTO()
                                .setRole("user".equals(m.getSenderType()) ? "user" : "assistant")
                                .setContent(m.getContent()))
                        .collect(Collectors.toList());

                AiChatResponseDTO aiResp = aiFeignClient.chat(
                        new AiChatRequestDTO().setSessionId(sessionId).setMessages(aiMessages)
                ).getData();

                ConsultMessage aiMsg = buildMsg(sessionId, "ai", null, "text", aiResp.getContent());
                consultMessageService.save(aiMsg);
                refreshLastMessageAt(session, aiMsg.getCreatedAt());
                pushFrame("consult.ai_message", sessionId, Map.of("message", toMessageVO(aiMsg)));

            } catch (Exception e) {
                log.error("AI 调用失败 sessionId={}", sessionId, e);
                ConsultMessage errMsg = buildMsg(sessionId, "system", null, "system_event",
                        "AI 暂时不可用，请稍后重试");
                consultMessageService.save(errMsg);
                pushFrame("consult.system_event", sessionId, Map.of("message", toMessageVO(errMsg)));
            }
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

        AiSummaryDTO summaryDTO = aiFeignClient.generateSummary(
                new AiSummaryRequestDTO().setSessionId(sessionId).setMessages(aiMessages)
        ).getData();

        AiSummary aiSummary = toAiSummary(summaryDTO);

        // 原子状态更新：仅当状态仍为 AI_CHATTING 时才转为 HUMAN_PENDING，防止并发重复转人工
        boolean updated = update(new LambdaUpdateWrapper<ConsultSession>()
                .eq(ConsultSession::getId, sessionId)
                .eq(ConsultSession::getStatus, SessionStatus.AI_CHATTING)
                .set(ConsultSession::getStatus, SessionStatus.HUMAN_PENDING));
        if (!updated) {
            throw new RuntimeException("会话状态已变更，请刷新后重试");
        }

        // aiSummary 通过 entity 更新（走 JacksonTypeHandler 序列化为 JSON）
        // 用新 entity 避免覆盖其他字段，但 status 有默认值 AI_CHATTING，必须显式置 null
        ConsultSession aiSummaryUpdate = new ConsultSession();
        aiSummaryUpdate.setId(sessionId);
        aiSummaryUpdate.setStatus(null);
        aiSummaryUpdate.setAiSummary(aiSummary);
        updateById(aiSummaryUpdate);

        // 状态更新成功后才写入 ai_summary 消息，避免并发重复写入
        try {
            String json = OBJECT_MAPPER.writeValueAsString(aiSummary);
            consultMessageService.save(buildMsg(sessionId, "ai", null, "ai_summary", json));
        } catch (Exception e) {
            log.warn("AI 小结 JSON 序列化失败", e);
        }

        // 通知专家
        try {
            ExpertBasicDTO expert = expertFeignClient.getExpertById(session.getExpertId()).getData();
            if (expert != null && expert.getUserId() != null) {
                notificationFeignClient.createNotification(new NotificationCreateDTO()
                        .setUserId(expert.getUserId())
                        .setType("consult.transfer_request")
                        .setTitle("新的转人工请求")
                        .setBody("用户发起转人工咨询，请及时接入")
                        .setPayload(Map.of("sessionId", sessionId)));
                // 实时推送到专家个人通知频道，触发前端接诊队列自动刷新
                messagingTemplate.convertAndSend(
                        "/topic/expert.user." + expert.getUserId(),
                        new StompMessageFrame("consult.queue_updated", sessionId,
                                Map.of("sessionId", sessionId), LocalDateTime.now().toString()));
            }
        } catch (Exception e) {
            log.warn("通知专家失败 sessionId={}", sessionId, e);
        }

        pushFrame("consult.transferred", sessionId,
                Map.of("status", "HUMAN_PENDING", "summary", aiSummary));

        return Map.of("status", "HUMAN_PENDING", "summary", aiSummary);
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
    public List<ExpertQueueItemVO> listExpertQueue(Long expertId, String status, int page, int pageSize) {
        LambdaQueryWrapper<ConsultSession> wrapper = new LambdaQueryWrapper<ConsultSession>()
                .eq(ConsultSession::getExpertId, expertId)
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
    public Map<String, Object> expertReply(Long sessionId, Long expertId, String content) {
        ConsultSession session = getById(sessionId);
        if (session == null || !session.getExpertId().equals(expertId)) {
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
        ConsultMessage msg = buildMsg(sessionId, "expert", expertId, "text", content);
        consultMessageService.save(msg);
        refreshLastMessageAt(session, msg.getCreatedAt());
        pushFrame("consult.expert_message", sessionId, Map.of("message", toMessageVO(msg)));
        return Map.of(
                "messageId", msg.getId(),
                "createdAt", msg.getCreatedAt(),
                "status", session.getStatus().name()
        );
    }

    // ===== 私有工具方法 =====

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
        vo.setName(expert.getRealName());
        vo.setAvatar(expert.getAvatar());
        vo.setRoleLabel(roleLabel(expert.getRoleType()));
        return vo;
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

    private AiSummary toAiSummary(AiSummaryDTO dto) {
        AiSummary s = new AiSummary();
        s.setMainComplaint(dto.getMainComplaint());
        s.setCourseOfDisease(dto.getCourseOfDisease());
        s.setSymptoms(dto.getSymptoms());
        s.setTrigger(dto.getTrigger());
        s.setRiskLevel(dto.getRiskLevel());
        s.setSuggestionDirection(dto.getSuggestionDirection());
        return s;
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
