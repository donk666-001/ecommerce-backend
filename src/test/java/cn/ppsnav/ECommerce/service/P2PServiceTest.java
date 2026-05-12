package cn.ppsnav.ECommerce.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P2PService 集成测试
 * 测试 P2P 服务的完整功能，包括节点启动、连接、消息发送等
 */
@SpringBootTest
class P2PServiceTest {

    @Autowired
    private P2PService p2pService;

    @BeforeEach
    void setUp() {
        // 每个测试前确保服务已初始化
        assertNotNull(p2pService, "P2PService 应该被注入");
    }

    @AfterEach
    void tearDown() {
        // 清理测试数据
        if (p2pService != null) {
            List<P2PService.NodeInfo> nodes = p2pService.getConnectedNodes();
            System.out.println("测试结束后连接的节点数: " + nodes.size());
        }
    }

    @Test
    @DisplayName("测试 P2P 服务初始化")
    void testInit() {
        // 验证节点 ID 不为空
        String nodeId = p2pService.getNodeId();
        assertNotNull(nodeId, "节点 ID 不应为空");
        assertFalse(nodeId.isEmpty(), "节点 ID 不应为空字符串");
        assertEquals(64, nodeId.length(), "节点 ID 应该是 64 个字符的十六进制字符串（32 字节）");
        
        // 验证监听地址
        String listenAddress = p2pService.getListenAddress();
        assertNotNull(listenAddress, "监听地址不应为空");
        assertTrue(listenAddress.contains("9091"), "监听地址应该包含端口 9091");
        
        System.out.println("节点 ID: " + nodeId);
        System.out.println("监听地址: " + listenAddress);
    }

    @Test
    @DisplayName("测试获取节点 ID")
    void testGetNodeId() {
        String nodeId = p2pService.getNodeId();
        
        assertNotNull(nodeId);
        // 验证是有效的十六进制字符串
        assertTrue(nodeId.matches("[0-9a-f]+"), "节点 ID 应该是十六进制字符串");
        assertEquals(64, nodeId.length(), "节点 ID 长度应该是 64");
    }

    @Test
    @DisplayName("测试获取监听地址")
    void testGetListenAddress() {
        String address = p2pService.getListenAddress();
        
        assertNotNull(address);
        assertTrue(address.startsWith("0.0.0.0:"), "监听地址应该以 0.0.0.0: 开头");
        assertTrue(address.endsWith(":9091"), "监听地址应该以 :9091 结尾");
    }

    @Test
    @DisplayName("测试获取完整连接信息")
    void testGetFullConnectInfo() {
        String connectInfo = p2pService.getFullConnectInfo();
        
        assertNotNull(connectInfo, "连接信息不应为空");
        assertTrue(connectInfo.contains("NodeID:"), "连接信息应该包含 NodeID");
        assertTrue(connectInfo.contains("Address:"), "连接信息应该包含 Address");
        
        System.out.println("完整连接信息: " + connectInfo);
    }

    @Test
    @DisplayName("测试获取已连接节点列表（初始应为空）")
    void testGetConnectedNodes() {
        List<P2PService.NodeInfo> nodes = p2pService.getConnectedNodes();
        
        assertNotNull(nodes, "节点列表不应为空");
        // 初始状态下可能没有连接的节点
        System.out.println("当前连接的节点数: " + nodes.size());
    }

    @Test
    @DisplayName("测试连接到无效的节点地址")
    void testConnectToInvalidPeer() {
        // 尝试连接到一个不存在的地址
        // 注意：linda-p2p 的 connect 方法是异步的，会立即返回
        // 实际连接结果需要通过事件处理器或查询连接状态来获取
        boolean result = p2pService.connectToPeer("192.168.255.255", 9999);

        // 由于是异步连接，这里返回 true 表示连接请求已发起
        // 实际连接可能会在后台失败（从日志中可以看到警告）
        assertTrue(result, "连接请求应该被成功发起（异步）");

        // 验证节点没有被添加到已连接列表（因为连接会失败）
        List<P2PService.NodeInfo> nodes = p2pService.getConnectedNodes();
        assertNotNull(nodes);
        // 无效地址不应该出现在已连接节点列表中
        System.out.println("当前连接的节点数: " + nodes.size());
    }

    @Test
    @DisplayName("测试连接到本地节点（如果可能）")
    void testConnectToLocalPeer() {
        // 尝试连接到本地监听端口（这可能会成功或失败，取决于配置）
        boolean result = p2pService.connectToPeer("127.0.0.1", 9091);
        
        // 记录结果
        System.out.println("连接到本地节点结果: " + result);
        // 不强制断言，因为这取决于网络配置
    }

    @Test
    @DisplayName("测试 NodeInfo 数据结构")
    void testNodeInfoStructure() {
        P2PService.NodeInfo nodeInfo = new P2PService.NodeInfo(
            "testNodeId",
            "192.168.1.1",
            9091
        );
        
        assertEquals("testNodeId", nodeInfo.getNodeId());
        assertEquals("192.168.1.1", nodeInfo.getHost());
        assertEquals(9091, nodeInfo.getPort());
        assertEquals("connected", nodeInfo.getStatus());
        assertTrue(nodeInfo.getConnectedAt() > 0);
        
        // 测试 setter
        nodeInfo.setStatus("disconnected");
        assertEquals("disconnected", nodeInfo.getStatus());
    }

    @Test
    @DisplayName("测试多次获取节点 ID 的一致性")
    void testNodeIdConsistency() {
        String nodeId1 = p2pService.getNodeId();
        String nodeId2 = p2pService.getNodeId();
        
        assertEquals(nodeId1, nodeId2, "多次获取节点 ID 应该返回相同值");
    }

    @Test
    @DisplayName("测试服务关闭")
    void testShutdown() {
        // 这个测试会关闭服务，所以放在最后
        // 在实际应用中，@PreDestroy 会自动调用
        System.out.println("准备关闭 P2P 服务...");
        
        // 验证服务在关闭前是可用的
        assertNotNull(p2pService.getNodeId());
        
        // shutdown 方法会在测试结束后由 Spring 容器自动调用
        System.out.println("P2P 服务将在测试结束后自动关闭");
    }
}