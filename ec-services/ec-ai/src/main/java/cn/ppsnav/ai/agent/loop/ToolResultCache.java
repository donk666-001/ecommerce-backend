package cn.ppsnav.ai.agent.loop;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 单次请求内的只读 Tool 结果缓存。
 * 非线程安全；每次请求创建一个新实例，不在请求间共享。
 * 相同指纹的 Tool 调用直接返回缓存结果，不重复查库。
 */
public class ToolResultCache {

    private final Map<String, String> cache = new HashMap<>();

    /** 判断指纹是否已有缓存 */
    public boolean contains(String fingerprint) {
        return cache.containsKey(fingerprint);
    }

    /** 获取缓存的 Tool 执行结果 JSON */
    public Optional<String> get(String fingerprint) {
        return Optional.ofNullable(cache.get(fingerprint));
    }

    /** 缓存 Tool 执行结果 JSON（只缓存成功结果） */
    public void put(String fingerprint, String resultJson) {
        cache.put(fingerprint, resultJson);
    }

    /** 当前缓存条目数 */
    public int size() {
        return cache.size();
    }
}
