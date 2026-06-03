package cn.ppsnav.ai.service;

import cn.ppsnav.ai.model.entity.AiButlerMessage;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.model.entity.AiButlerSession;
import cn.ppsnav.ai.model.vo.butler.AiButlerMessageVO;
import cn.ppsnav.ai.model.vo.butler.AiButlerSessionVO;

import java.util.List;

public interface AiButlerService {

    AiButlerSessionVO createSession(Long userId, String title);

    List<AiButlerSessionVO> listSessions(Long userId, int page, int pageSize);

    void deleteSession(Long sessionId, Long userId);

    List<AiButlerMessageVO> listMessages(Long sessionId, Long userId, Long before, int pageSize);

    AiButlerSession validateSessionOwnership(Long sessionId, Long userId);

    AiButlerRequest findExistingRequest(String requestId);

    AiButlerRequest createRequest(String requestId, Long sessionId, Long userId);

    void updateRequestStatus(String requestId, String status);

    AiButlerMessage saveUserMessage(Long sessionId, String requestId, String content);

    AiButlerMessage createAssistantMessagePlaceholder(Long sessionId, String requestId);

    void completeAssistantMessage(Long messageId, String content, String contentType, String structuredJson);

    void interruptMessage(Long messageId);

    void updateSessionLastMessage(Long sessionId, String userMessageExcerpt);

    void cancelRequest(String requestId, Long userId);
}
