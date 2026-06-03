package cn.ppsnav.ai.agent.loop;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * Tool 调用指纹生成器。
 * 指纹格式：SHA-256(toolName | normalizedJsonArguments | userId)
 * 规范化 JSON：Jackson 按字段名升序排序后序列化，确保相同参数生成稳定指纹。
 */
@Slf4j
public final class ToolInvocationFingerprint {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ToolInvocationFingerprint() {}

    /**
     * 根据 Tool 名称、参数 JSON 和 userId 生成调用指纹。
     *
     * @param toolName     Tool 名称（来自 @Tool name 属性）
     * @param argumentsJson 模型传入的参数 JSON 字符串
     * @param userId       服务端注入的 userId（禁止从模型传入）
     * @return 十六进制 SHA-256 指纹字符串
     */
    public static String compute(String toolName, String argumentsJson, Long userId) {
        String normalized = normalizeJson(argumentsJson);
        String raw = toolName + "|" + normalized + "|" + userId;
        return sha256(raw);
    }

    /**
     * 将参数 JSON 解析为 TreeMap（键名升序）后重新序列化，消除字段顺序差异。
     */
    @SuppressWarnings("unchecked")
    private static String normalizeJson(String json) {
        if (json == null || json.isBlank()) {
            return "{}";
        }
        try {
            Map<String, Object> raw = MAPPER.readValue(json, Map.class);
            TreeMap<String, Object> sorted = new TreeMap<>(raw);
            return MAPPER.writeValueAsString(sorted);
        } catch (Exception e) {
            log.warn("参数 JSON 规范化失败，使用原始字符串作为指纹输入，json={}", json);
            return json;
        }
    }

    private static String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            // SHA-256 始终可用，此处不应到达
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }
}
