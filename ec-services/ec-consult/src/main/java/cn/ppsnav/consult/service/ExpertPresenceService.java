package cn.ppsnav.consult.service;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线专家状态维护服务（内存单例，单实例部署）。
 * 专家 STOMP 连接时 markOnline，断连时 markOffline。
 */
@Service
public class ExpertPresenceService {

    /** 当前在线的专家 ID 集合（线程安全） */
    private final Set<Long> onlineExpertIds = ConcurrentHashMap.newKeySet();

    public void markOnline(Long expertId) {
        onlineExpertIds.add(expertId);
    }

    public void markOffline(Long expertId) {
        onlineExpertIds.remove(expertId);
    }

    public boolean isOnline(Long expertId) {
        return onlineExpertIds.contains(expertId);
    }

    /** 返回只读快照，供 Feign 接口序列化 */
    public Set<Long> getOnlineExpertIds() {
        return Collections.unmodifiableSet(onlineExpertIds);
    }
}
