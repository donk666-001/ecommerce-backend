package cn.ppsnav.ECommerce.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.linda.p2p.P2pConfig;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P2pConfig 配置单元测试
 * 测试 P2P 配置的正确性
 */
class P2pConfigTest {

    @Test
    @DisplayName("测试 P2pConfig 默认值")
    void testP2pConfigDefaultValues() {
        P2pConfig config = new P2pConfig();
        
        // 验证默认值
        // 注意：P2pConfig 可能会尝试获取公网IP，并设置默认端口
        assertNotNull(config, "配置对象不应为空");
        // 端口默认值可能是 18888 或其他值，取决于实现
        assertTrue(config.getPort() >= 0, "端口应该是非负数");
        // NetworkId 默认为 1（不是 0）
        assertEquals(1, config.getNetworkId());
        // NodeID 默认会生成一个字节数组（不是 null）
        assertNotNull(config.getNodeID());
        assertTrue(config.getNodeID().length > 0, "NodeID 应该是非空字节数组");
    }

    @Test
    @DisplayName("测试 P2pConfig IP 地址设置")
    void testP2pConfigIpSetting() {
        P2pConfig config = new P2pConfig();
        
        config.setIp("0.0.0.0");
        assertEquals("0.0.0.0", config.getIp());
        
        config.setIp("127.0.0.1");
        assertEquals("127.0.0.1", config.getIp());
        
        config.setIp("192.168.1.100");
        assertEquals("192.168.1.100", config.getIp());
    }

    @Test
    @DisplayName("测试 P2pConfig 端口设置")
    void testP2pConfigPortSetting() {
        P2pConfig config = new P2pConfig();
        
        config.setPort(9091);
        assertEquals(9091, config.getPort());
        
        config.setPort(8080);
        assertEquals(8080, config.getPort());
        
        // 测试边界值
        config.setPort(1);
        assertEquals(1, config.getPort());
        
        config.setPort(65535);
        assertEquals(65535, config.getPort());
    }

    @Test
    @DisplayName("测试 P2pConfig NetworkId 设置")
    void testP2pConfigNetworkIdSetting() {
        P2pConfig config = new P2pConfig();
        
        config.setNetworkId(1);
        assertEquals(1, config.getNetworkId());
        
        config.setNetworkId(100);
        assertEquals(100, config.getNetworkId());
    }

    @Test
    @DisplayName("测试 P2pConfig NodeID 设置")
    void testP2pConfigNodeIdSetting() {
        P2pConfig config = new P2pConfig();
        
        byte[] nodeId = new byte[32];
        for (int i = 0; i < nodeId.length; i++) {
            nodeId[i] = (byte) i;
        }
        
        config.setNodeID(nodeId);
        
        assertNotNull(config.getNodeID());
        assertEquals(32, config.getNodeID().length);
        assertArrayEquals(nodeId, config.getNodeID());
    }

    @Test
    @DisplayName("测试 P2pConfig 连接数配置")
    void testP2pConfigConnectionSettings() {
        P2pConfig config = new P2pConfig();
        
        config.setMinConnections(5);
        assertEquals(5, config.getMinConnections());
        
        config.setMaxConnections(50);
        assertEquals(50, config.getMaxConnections());
        
        config.setMinActiveConnections(3);
        assertEquals(3, config.getMinActiveConnections());
        
        config.setMaxConnectionsWithSameIp(3);
        assertEquals(3, config.getMaxConnectionsWithSameIp());
    }

    @Test
    @DisplayName("测试 P2pConfig 功能开关")
    void testP2pConfigFeatureFlags() {
        P2pConfig config = new P2pConfig();
        
        // 测试节点发现
        config.setDiscoverEnable(true);
        assertTrue(config.isDiscoverEnable());
        
        config.setDiscoverEnable(false);
        assertFalse(config.isDiscoverEnable());
        
        // 测试节点检测
        config.setNodeDetectEnable(true);
        assertTrue(config.isNodeDetectEnable());
        
        config.setNodeDetectEnable(false);
        assertFalse(config.isNodeDetectEnable());
        
        // 测试断开策略
        config.setDisconnectionPolicyEnable(true);
        assertTrue(config.isDisconnectionPolicyEnable());
        
        config.setDisconnectionPolicyEnable(false);
        assertFalse(config.isDisconnectionPolicyEnable());
    }

    @Test
    @DisplayName("测试 P2pConfig 完整配置")
    void testP2pConfigFullConfiguration() {
        P2pConfig config = new P2pConfig();
        
        // 设置所有常用配置
        config.setIp("0.0.0.0");
        config.setPort(9091);
        config.setNetworkId(1);
        config.setMinConnections(5);
        config.setMaxConnections(50);
        config.setMinActiveConnections(3);
        config.setMaxConnectionsWithSameIp(3);
        config.setDiscoverEnable(true);
        config.setNodeDetectEnable(true);
        
        byte[] nodeId = new byte[32];
        java.security.SecureRandom random = new java.security.SecureRandom();
        random.nextBytes(nodeId);
        config.setNodeID(nodeId);
        
        // 验证所有配置
        assertEquals("0.0.0.0", config.getIp());
        assertEquals(9091, config.getPort());
        assertEquals(1, config.getNetworkId());
        assertEquals(5, config.getMinConnections());
        assertEquals(50, config.getMaxConnections());
        assertEquals(3, config.getMinActiveConnections());
        assertEquals(3, config.getMaxConnectionsWithSameIp());
        assertTrue(config.isDiscoverEnable());
        assertTrue(config.isNodeDetectEnable());
        assertNotNull(config.getNodeID());
        assertEquals(32, config.getNodeID().length);
    }

    @Test
    @DisplayName("测试 P2pConfig 多次修改配置")
    void testP2pConfigMultipleModifications() {
        P2pConfig config = new P2pConfig();
        
        // 第一次设置
        config.setPort(9091);
        assertEquals(9091, config.getPort());
        
        // 第二次修改
        config.setPort(8080);
        assertEquals(8080, config.getPort());
        
        // 第三次修改
        config.setPort(3030);
        assertEquals(3030, config.getPort());
    }

    @Test
    @DisplayName("测试 P2pConfig IPv6 地址")
    void testP2pConfigIpv6Address() {
        P2pConfig config = new P2pConfig();
        
        config.setIpv6("::1");
        assertEquals("::1", config.getIpv6());
        
        config.setIpv6("fe80::1");
        assertEquals("fe80::1", config.getIpv6());
    }

    @Test
    @DisplayName("测试 P2pConfig LAN IP 地址")
    void testP2pConfigLanIp() {
        P2pConfig config = new P2pConfig();
        
        config.setLanIp("192.168.1.100");
        assertEquals("192.168.1.100", config.getLanIp());
        
        config.setLanIp("10.0.0.50");
        assertEquals("10.0.0.50", config.getLanIp());
    }

    @Test
    @DisplayName("测试 P2pConfig toString 方法")
    void testP2pConfigToString() {
        P2pConfig config = new P2pConfig();
        config.setIp("0.0.0.0");
        config.setPort(9091);
        
        String toString = config.toString();
        
        assertNotNull(toString);
        assertTrue(toString.contains("P2pConfig"));
    }
}
