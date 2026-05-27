package cn.ppsnav.consult.service;

import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 在线专家状态维护服务（内存单例，单实例部署）。
 * 使用引用计数支持同一专家多 Tab 连接：仅在首次连接时标记上线，所有连接断开后才标记下线。
 */
@Service
public class ExpertPresenceService {

    /** 专家 ID → 活跃连接数（线程安全） */
    private final ConcurrentHashMap<Long, AtomicInteger> connectionCounts = new ConcurrentHashMap<>();

    /**
     * 增加引用计数。
     * @return true 表示 0→1 转换（首次上线），应广播 online
     */
    public boolean markOnline(Long expertId) {
        AtomicInteger counter = connectionCounts.computeIfAbsent(expertId, k -> new AtomicInteger(0));
        return counter.incrementAndGet() == 1;
    }

    /**
     * 减少引用计数。仅在计数归零时返回 true（最后一次下线）。
     * 对未知 expertId 或负计数做防御性清理。
     */
    public boolean markOffline(Long expertId) {
        AtomicInteger counter = connectionCounts.get(expertId);
        if (counter == null) return false;
        int remaining = counter.decrementAndGet();
        if (remaining <= 0) {
            connectionCounts.remove(expertId);
            return remaining == 0; // 仅正常 1→0 返回 true，负数视为异常干净
        }
        return false;
    }

    public boolean isOnline(Long expertId) {
        AtomicInteger counter = connectionCounts.get(expertId);
        return counter != null && counter.get() > 0;
    }

    /**
     * 返回当前在线专家 ID 集合。ConcurrentHashMap.keySet() 是弱一致性视图，
     * 并发 markOnline/markOffline 可能未反映，但秒级延迟对在线状态可接受。
     */
    public Set<Long> getOnlineExpertIds() {
        return connectionCounts.keySet();
    }
}
