package cn.ppsnav.consult.service;

import cn.ppsnav.consult.model.entity.ConsultMessage;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * 咨询消息 Service 接口
 */
public interface ConsultMessageService extends IService<ConsultMessage> {

    /**
     * 按时间顺序查询历史消息
     * @param sessionId 会话 ID
     * @param beforeId  只取 ID 小于此值的消息（分页用），null 表示从最新开始
     * @param pageSize  条数上限
     */
    List<ConsultMessage> getHistory(Long sessionId, Long beforeId, int pageSize);
}
