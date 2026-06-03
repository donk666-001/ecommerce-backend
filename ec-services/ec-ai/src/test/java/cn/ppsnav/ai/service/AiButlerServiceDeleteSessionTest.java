package cn.ppsnav.ai.service;

import cn.ppsnav.ai.mapper.AiButlerMessageMapper;
import cn.ppsnav.ai.mapper.AiButlerRequestMapper;
import cn.ppsnav.ai.mapper.AiButlerSessionMapper;
import cn.ppsnav.ai.model.entity.AiButlerRequest;
import cn.ppsnav.ai.model.entity.AiButlerSession;
import cn.ppsnav.ai.service.impl.AiButlerServiceImpl;
import cn.ppsnav.common.core.exception.BusinessException;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiButlerServiceDeleteSessionTest {

    @Mock AiButlerSessionMapper sessionMapper;
    @Mock AiButlerMessageMapper messageMapper;
    @Mock AiButlerRequestMapper requestMapper;

    private AiButlerServiceImpl service;

    @BeforeAll
    static void initMybatisPlusLambdaCache() {
        Configuration config = new Configuration();

        MapperBuilderAssistant requestAssistant = new MapperBuilderAssistant(config, "");
        requestAssistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerRequestMapper");
        TableInfoHelper.initTableInfo(requestAssistant, AiButlerRequest.class);

        MapperBuilderAssistant sessionAssistant = new MapperBuilderAssistant(config, "");
        sessionAssistant.setCurrentNamespace("cn.ppsnav.ai.mapper.AiButlerSessionMapper");
        TableInfoHelper.initTableInfo(sessionAssistant, AiButlerSession.class);
    }

    @BeforeEach
    void setUp() {
        service = new AiButlerServiceImpl(sessionMapper, messageMapper, requestMapper);
    }

    @Test
    void deleteSession_marksSessionDeletedAndCancelsRunningRequests() {
        AiButlerSession session = buildSession(12L, 3L, "ACTIVE");
        when(sessionMapper.selectById(12L)).thenReturn(session);

        service.deleteSession(12L, 3L);

        ArgumentCaptor<AiButlerSession> sessionCaptor = ArgumentCaptor.forClass(AiButlerSession.class);
        verify(sessionMapper).updateById(sessionCaptor.capture());
        verify(requestMapper).update(any());

        assertThat(sessionCaptor.getValue().getStatus()).isEqualTo("DELETED");
    }

    @Test
    void validateSessionOwnership_deletedSessionThrowsNotFound() {
        when(sessionMapper.selectById(12L)).thenReturn(buildSession(12L, 3L, "DELETED"));

        assertThatThrownBy(() -> service.validateSessionOwnership(12L, 3L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("会话不存在");
    }

    private AiButlerSession buildSession(Long id, Long userId, String status) {
        AiButlerSession session = new AiButlerSession();
        session.setId(id);
        session.setUserId(userId);
        session.setTitle("新对话");
        session.setStatus(status);
        session.setLastMessageAt(LocalDateTime.now());
        return session;
    }
}
