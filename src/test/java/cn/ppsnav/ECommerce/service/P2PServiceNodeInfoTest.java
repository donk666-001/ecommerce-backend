package cn.ppsnav.ECommerce.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P2PService NodeInfo 单元测试
 * 独立测试 NodeInfo 数据结构，不依赖 Spring 容器
 */
class P2PServiceNodeInfoTest {

    private P2PService.NodeInfo nodeInfo;

    @BeforeEach
    void setUp() {
        nodeInfo = new P2PService.NodeInfo(
            "abc123def456",
            "192.168.1.100",
            9091
        );
    }

    @Test
    @DisplayName("测试 NodeInfo 构造函数")
    void testConstructor() {
        assertNotNull(nodeInfo);
        assertEquals("abc123def456", nodeInfo.getNodeId());
        assertEquals("192.168.1.100", nodeInfo.getHost());
        assertEquals(9091, nodeInfo.getPort());
        assertEquals("connected", nodeInfo.getStatus());
        assertTrue(nodeInfo.getConnectedAt() > 0);
    }

    @Test
    @DisplayName("测试 NodeInfo Getter 和 Setter - nodeId")
    void testNodeIdGetterSetter() {
        assertEquals("abc123def456", nodeInfo.getNodeId());
        
        nodeInfo.setNodeId("newNodeId789");
        assertEquals("newNodeId789", nodeInfo.getNodeId());
    }

    @Test
    @DisplayName("测试 NodeInfo Getter 和 Setter - host")
    void testHostGetterSetter() {
        assertEquals("192.168.1.100", nodeInfo.getHost());
        
        nodeInfo.setHost("10.0.0.1");
        assertEquals("10.0.0.1", nodeInfo.getHost());
    }

    @Test
    @DisplayName("测试 NodeInfo Getter 和 Setter - port")
    void testPortGetterSetter() {
        assertEquals(9091, nodeInfo.getPort());
        
        nodeInfo.setPort(8080);
        assertEquals(8080, nodeInfo.getPort());
    }

    @Test
    @DisplayName("测试 NodeInfo Getter 和 Setter - status")
    void testStatusGetterSetter() {
        assertEquals("connected", nodeInfo.getStatus());
        
        nodeInfo.setStatus("disconnected");
        assertEquals("disconnected", nodeInfo.getStatus());
        
        nodeInfo.setStatus("connecting");
        assertEquals("connecting", nodeInfo.getStatus());
    }

    @Test
    @DisplayName("测试 NodeInfo connectedAt 时间戳")
    void testConnectedAt() {
        long connectedAt = nodeInfo.getConnectedAt();
        assertTrue(connectedAt > 0, "连接时间应该大于 0");
        
        // 验证时间戳是最近创建的（在 1 秒内）
        long currentTime = System.currentTimeMillis();
        assertTrue(currentTime - connectedAt < 1000, "连接时间应该是最近创建的");
    }

    @Test
    @DisplayName("测试 NodeInfo 状态变更")
    void testStatusTransitions() {
        // 初始状态
        assertEquals("connected", nodeInfo.getStatus());
        
        // 变更为断开
        nodeInfo.setStatus("disconnected");
        assertEquals("disconnected", nodeInfo.getStatus());
        
        // 变更为重新连接
        nodeInfo.setStatus("reconnecting");
        assertEquals("reconnecting", nodeInfo.getStatus());
        
        // 变更为已连接
        nodeInfo.setStatus("connected");
        assertEquals("connected", nodeInfo.getStatus());
    }

    @Test
    @DisplayName("测试 NodeInfo 使用不同参数创建")
    void testNodeInfoWithDifferentParameters() {
        P2PService.NodeInfo node1 = new P2PService.NodeInfo("node1", "192.168.1.1", 8080);
        P2PService.NodeInfo node2 = new P2PService.NodeInfo("node2", "192.168.1.2", 9090);
        P2PService.NodeInfo node3 = new P2PService.NodeInfo("node3", "10.0.0.1", 3030);
        
        assertNotEquals(node1.getNodeId(), node2.getNodeId());
        assertNotEquals(node1.getHost(), node2.getHost());
        assertNotEquals(node1.getPort(), node2.getPort());
        
        assertEquals("node3", node3.getNodeId());
        assertEquals("10.0.0.1", node3.getHost());
        assertEquals(3030, node3.getPort());
    }

    @Test
    @DisplayName("测试 NodeInfo 端口范围")
    void testPortRange() {
        // 测试有效端口
        P2PService.NodeInfo node1 = new P2PService.NodeInfo("test", "127.0.0.1", 1);
        assertEquals(1, node1.getPort());
        
        P2PService.NodeInfo node2 = new P2PService.NodeInfo("test", "127.0.0.1", 65535);
        assertEquals(65535, node2.getPort());
        
        // 修改端口
        node1.setPort(8080);
        assertEquals(8080, node1.getPort());
    }

    @Test
    @DisplayName("测试 NodeInfo 空值处理")
    void testNullHandling() {
        P2PService.NodeInfo node = new P2PService.NodeInfo(null, null, 0);
        
        assertNull(node.getNodeId());
        assertNull(node.getHost());
        assertEquals(0, node.getPort());
        
        // 设置非空值
        node.setNodeId("validId");
        node.setHost("192.168.1.1");
        
        assertEquals("validId", node.getNodeId());
        assertEquals("192.168.1.1", node.getHost());
    }

    @Test
    @DisplayName("测试 NodeInfo 多次修改同一字段")
    void testMultipleModifications() {
        nodeInfo.setPort(8080);
        assertEquals(8080, nodeInfo.getPort());
        
        nodeInfo.setPort(9090);
        assertEquals(9090, nodeInfo.getPort());
        
        nodeInfo.setPort(3000);
        assertEquals(3000, nodeInfo.getPort());
    }
}
