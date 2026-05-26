package cn.ppsnav.consult.service.impl;

import cn.ppsnav.consult.mapper.ConsultMessageMapper;
import cn.ppsnav.consult.model.entity.ConsultMessage;
import cn.ppsnav.consult.service.ConsultMessageService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 咨询消息 Service 实现
 */
@Service
public class ConsultMessageServiceImpl extends ServiceImpl<ConsultMessageMapper, ConsultMessage>
        implements ConsultMessageService {

    @Override
    public List<ConsultMessage> getHistory(Long sessionId, Long beforeId, int pageSize) {
        LambdaQueryWrapper<ConsultMessage> wrapper = new LambdaQueryWrapper<ConsultMessage>()
                .eq(ConsultMessage::getSessionId, sessionId)
                .orderByDesc(ConsultMessage::getId);
        if (beforeId != null) {
            wrapper.lt(ConsultMessage::getId, beforeId);
        }
        wrapper.last("LIMIT " + pageSize);
        // 查出后反转为时间顺序（升序）
        List<ConsultMessage> messages = list(wrapper);
        Collections.reverse(messages);
        return messages;
    }
}
