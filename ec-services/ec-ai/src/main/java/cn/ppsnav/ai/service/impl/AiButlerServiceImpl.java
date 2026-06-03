package cn.ppsnav.ai.service.impl;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMapper;
import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.model.entity.AiButlerSession;
import cn.ppsnav.ai.model.vo.butler.AiButlerMessageVO;
import cn.ppsnav.ai.model.vo.butler.AiButlerSessionVO;
import cn.ppsnav.ai.service.AiButlerService;
import cn.ppsnav.common.core.enums.ResponseCode;
import cn.ppsnav.common.core.exception.BusinessException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiButlerServiceImpl implements AiButlerService {

    private static final String DEFAULT_SESSION_TITLE = "新对话";

    private final AiButlerSessionMapper sessionMapper;
    private final AiButlerMessageMapper messageMapper;
    private final AiButlerRequestMapper requestMapper;

    @Override
    @Transactional
    public AiButlerSessionVO createSession(Long userId, String title) {
        AiButlerSession session = new AiButlerSession();
        session.setUserId(userId);
        session.setTitle(title != null && !title.isBlank() ? title : DEFAULT_SESSION_TITLE);
        session.setStatus("ACTIVE");
        session.setLastMessageAt(LocalDateTime.now());
        sessionMapper.insert(session);
        return toSessionVO(session);
    }

    @Override
    public List<AiButlerSessionVO> listSessions(Long userId, int page, int pageSize) {
        int offset = Math.max(0, (page - 1)) * pageSize;
        List<AiButlerSession> sessions = sessionMapper.selectList(
                new LambdaQueryWrapper<AiButlerSession>()
                        .eq(AiButlerSession::getUserId, userId)
                        .eq(AiButlerSession::getStatus, "ACTIVE")
                        .orderByDesc(AiButlerSession::getLastMessageAt)
                        .last("LIMIT " + pageSize + " OFFSET " + offset));
        return sessions.stream().map(this::toSessionVO).toList();
    }

    @Override
    @Transactional
    public void deleteSession(Long sessionId, Long userId) {
        AiButlerSession session = validateSessionOwnership(sessionId, userId);

        requestMapper.update(new LambdaUpdateWrapper<AiButlerRequest>()
                .eq(AiButlerRequest::getSessionId, sessionId)
                .eq(AiButlerRequest::getStatus, "RUNNING")
                .set(AiButlerRequest::getStatus, "CANCELLED"));

        session.setStatus("DELETED");
        sessionMapper.updateById(session);
    }

    @Override
    public AiButlerSession validateSessionOwnership(Long sessionId, Long userId) {
        AiButlerSession session = sessionMapper.selectById(sessionId);
        if (session == null || !"ACTIVE".equals(session.getStatus())) {
            throw new BusinessException(ResponseCode.NOT_FOUND, "会话不存在");
        }
        if (!session.getUserId().equals(userId)) {
            throw new BusinessException(ResponseCode.FORBIDDEN, "无权访问此会话");
        }
        return session;
    }

    @Override
    public List<AiButlerMessageVO> listMessages(Long sessionId, Long userId, Long before, int pageSize) {
        validateSessionOwnership(sessionId, userId);
        LambdaQueryWrapper<AiButlerMessage> wrapper = new LambdaQueryWrapper<AiButlerMessage>()
                .eq(AiButlerMessage::getSessionId, sessionId)
                .orderByDesc(AiButlerMessage::getId)
                .last("LIMIT " + Math.min(pageSize, 100));
        if (before != null) {
            wrapper.lt(AiButlerMessage::getId, before);
        }
        List<AiButlerMessage> messages = messageMapper.selectList(wrapper);
        List<AiButlerMessage> orderedMessages = new ArrayList<>(messages);
        Collections.reverse(orderedMessages);
        return orderedMessages.stream().map(this::toMessageVO).toList();
    }

    @Override
    @Transactional
    public AiButlerMessage saveUserMessage(Long sessionId, String requestId, String content) {
        AiButlerMessage message = new AiButlerMessage();
        message.setSessionId(sessionId);
        message.setRequestId(requestId);
        message.setRole("USER");
        message.setContentType("TEXT");
        message.setStatus("COMPLETED");
        message.setContent(content);
        messageMapper.insert(message);
        return message;
    }

    @Override
    @Transactional
    public AiButlerMessage createAssistantMessagePlaceholder(Long sessionId, String requestId) {
        AiButlerMessage message = new AiButlerMessage();
        message.setSessionId(sessionId);
        message.setRequestId(requestId);
        message.setRole("ASSISTANT");
        message.setContentType("TEXT");
        message.setStatus("GENERATING");
        messageMapper.insert(message);
        return message;
    }

    @Override
    @Transactional
    public void completeAssistantMessage(Long messageId, String content, String contentType, String structuredJson) {
        messageMapper.update(new LambdaUpdateWrapper<AiButlerMessage>()
                .eq(AiButlerMessage::getId, messageId)
                .set(AiButlerMessage::getContent, content)
                .set(AiButlerMessage::getContentType, contentType != null ? contentType : "TEXT")
                .set(AiButlerMessage::getStructuredJson, structuredJson)
                .set(AiButlerMessage::getStatus, "COMPLETED"));
    }

    @Override
    @Transactional
    public void interruptMessage(Long messageId) {
        messageMapper.update(new LambdaUpdateWrapper<AiButlerMessage>()
                .eq(AiButlerMessage::getId, messageId)
                .set(AiButlerMessage::getStatus, "INTERRUPTED"));
    }

    @Override
    @Transactional
    public void updateSessionLastMessage(Long sessionId, String userMessageExcerpt) {
        AiButlerSession session = sessionMapper.selectById(sessionId);
        if (session == null) return;

        session.setLastMessageAt(LocalDateTime.now());
        if (DEFAULT_SESSION_TITLE.equals(session.getTitle()) && userMessageExcerpt != null && !userMessageExcerpt.isBlank()) {
            String excerpt = userMessageExcerpt.length() > 20
                    ? userMessageExcerpt.substring(0, 20) + "..."
                    : userMessageExcerpt;
            session.setTitle(excerpt);
        }
        sessionMapper.updateById(session);
    }

    @Override
    public AiButlerRequest findExistingRequest(String requestId) {
        return requestMapper.selectByRequestId(requestId);
    }

    @Override
    @Transactional
    public AiButlerRequest createRequest(String requestId, Long sessionId, Long userId) {
        AiButlerRequest request = new AiButlerRequest();
        request.setRequestId(requestId);
        request.setSessionId(sessionId);
        request.setUserId(userId);
        request.setStatus("RUNNING");
        request.setLastEventSeq(0L);
        requestMapper.insert(request);
        return request;
    }

    @Override
    @Transactional
    public void updateRequestStatus(String requestId, String status) {
        requestMapper.update(new LambdaUpdateWrapper<AiButlerRequest>()
                .eq(AiButlerRequest::getRequestId, requestId)
                .set(AiButlerRequest::getStatus, status));
    }

    @Override
    @Transactional
    public void cancelRequest(String requestId, Long userId) {
        AiButlerRequest request = requestMapper.selectByRequestId(requestId);
        if (request == null) {
            throw new BusinessException(ResponseCode.NOT_FOUND, "请求不存在");
        }
        if (!request.getUserId().equals(userId)) {
            throw new BusinessException(ResponseCode.FORBIDDEN, "无权取消此请求");
        }
        if ("RUNNING".equals(request.getStatus())) {
            updateRequestStatus(requestId, "CANCELLED");
        }
    }

    private AiButlerSessionVO toSessionVO(AiButlerSession session) {
        AiButlerSessionVO vo = new AiButlerSessionVO();
        vo.setSessionId(session.getId());
        vo.setTitle(session.getTitle());
        vo.setStatus(session.getStatus());
        vo.setLastMessageAt(session.getLastMessageAt());
        vo.setCreatedAt(session.getCreatedAt());
        return vo;
    }

    private AiButlerMessageVO toMessageVO(AiButlerMessage message) {
        AiButlerMessageVO vo = new AiButlerMessageVO();
        vo.setMessageId(message.getId());
        vo.setRequestId(message.getRequestId());
        vo.setRole(message.getRole());
        vo.setContentType(message.getContentType());
        vo.setStatus(message.getStatus());
        vo.setContent(message.getContent());
        vo.setStructuredJson(message.getStructuredJson());
        vo.setCreatedAt(message.getCreatedAt());
        return vo;
    }
}
