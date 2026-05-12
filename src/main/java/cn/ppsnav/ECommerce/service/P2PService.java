package cn.ppsnav.ECommerce.service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.linda.p2p.P2pConfig;
import org.linda.p2p.P2pEventHandler;
import org.linda.p2p.P2pService;
import org.linda.p2p.connection.Channel;
import org.linda.p2p.discover.Node;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * P2P 通信服务
 * 基于 linda-protocol libp2p 实现点对点通信和 NAT 穿透
 */
@Service
public class P2PService {
    private static final Logger log = LoggerFactory.getLogger(P2PService.class);

    private P2pService p2pService;
    private P2pConfig p2pConfig;
    
    // 存储已连接的节点信息
    private final Map<String, NodeInfo> connectedNodes = new ConcurrentHashMap<>();

    /**
     * 节点信息
     */
    public static class NodeInfo {
        private String nodeId;
        private String host;
        private int port;
        private long connectedAt;
        private String status;

        public NodeInfo(String nodeId, String host, int port) {
            this.nodeId = nodeId;
            this.host = host;
            this.port = port;
            this.connectedAt = System.currentTimeMillis();
            this.status = "connected";
        }

        public String getNodeId() { return nodeId; }
        public void setNodeId(String nodeId) { this.nodeId = nodeId; }
        
        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }
        
        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
        
        public long getConnectedAt() { return connectedAt; }
        public void setConnectedAt(long connectedAt) { this.connectedAt = connectedAt; }
        
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    @PostConstruct
    public void init() {
        try {
            startP2PNode();
            log.info("P2P 服务初始化完成");
        } catch (Exception e) {
            log.error("P2P 服务初始化失败", e);
        }
    }

    /**
     * 启动 P2P 节点
     */
    private void startP2PNode() {
        try {
            // 创建 P2P 配置
            p2pConfig = new P2pConfig();
            p2pConfig.setIp("0.0.0.0");
            p2pConfig.setPort(9091);
            p2pConfig.setNetworkId(1);
            p2pConfig.setMinConnections(5);
            p2pConfig.setMaxConnections(50);
            p2pConfig.setMinActiveConnections(3);
            p2pConfig.setMaxConnectionsWithSameIp(3);
            p2pConfig.setDiscoverEnable(true);
            p2pConfig.setNodeDetectEnable(true);
            
            // 生成节点 ID（使用随机字节）
            byte[] nodeId = new byte[32];
            java.security.SecureRandom random = new java.security.SecureRandom();
            random.nextBytes(nodeId);
            p2pConfig.setNodeID(nodeId);
            
            // 创建 P2P 服务实例
            p2pService = new P2pService();
            
            // 注册事件处理器
            p2pService.register(new P2pEventHandler() {
                @Override
                public void onConnect(Channel channel) {
                    try {
                        Node remoteNode = channel.getNode();
                        if (remoteNode != null) {
                            String nodeId = remoteNode.getHexId();
                            log.info("新节点连接: {} from {}:{}", 
                                nodeId, 
                                remoteNode.getHostV4(), 
                                remoteNode.getPort());
                            
                            connectedNodes.put(nodeId, new NodeInfo(
                                nodeId,
                                remoteNode.getHostV4(),
                                remoteNode.getPort()
                            ));
                        }
                    } catch (Exception e) {
                        log.error("处理新连接时出错", e);
                    }
                }
                
                @Override
                public void onDisconnect(Channel channel) {
                    try {
                        Node remoteNode = channel.getNode();
                        if (remoteNode != null) {
                            String nodeId = remoteNode.getHexId();
                            log.info("节点断开连接: {}", nodeId);
                            connectedNodes.remove(nodeId);
                        }
                    } catch (Exception e) {
                        log.error("处理断开连接时出错", e);
                    }
                }
                
                @Override
                public void onMessage(Channel channel, byte[] data) {
                    try {
                        Node remoteNode = channel.getNode();
                        if (remoteNode != null) {
                            log.debug("收到来自节点 {} 的消息，长度: {}", 
                                remoteNode.getHexId(), data.length);
                        }
                    } catch (Exception e) {
                        log.error("处理消息时出错", e);
                    }
                }
            });
            
            // 启动 P2P 服务
            p2pService.start(p2pConfig);
            
            log.info("P2P 节点已启动");
            log.info("节点 ID: {}", getNodeId());
            log.info("监听地址: {}:{}", p2pConfig.getIp(), p2pConfig.getPort());
            
        } catch (Exception e) {
            log.error("启动 P2P 节点失败", e);
            throw new RuntimeException("启动 P2P 节点失败", e);
        }
    }

    /**
     * 连接到远程节点
     * @param host 目标节点的主机地址
     * @param port 目标节点的端口
     * @return 连接请求是否成功发起（注意：这是异步操作，不代表连接已成功建立）
     */
    public boolean connectToPeer(String host, int port) {
        if (p2pService == null) {
            log.error("P2P 节点未启动");
            return false;
        }

        try {
            log.info("尝试连接到节点: {}:{}", host, port);
            InetSocketAddress address = new InetSocketAddress(host, port);
            p2pService.connect(address);
            log.info("连接请求已发起: {}:{}", host, port);
            return true;
        } catch (Exception e) {
            log.error("连接节点失败: {}:{}", host, port, e);
            return false;
        }
    }


    /**
     * 通过 Node 对象连接到远程节点
     * @param node 目标节点
     */
    public boolean connectToPeer(Node node) {
        if (p2pService == null) {
            log.error("P2P 节点未启动");
            return false;
        }
        
        try {
            log.info("尝试连接到节点: {}", node.getHexId());
            p2pService.connect(node, null);
            log.info("成功连接到节点: {}", node.getHexId());
            return true;
        } catch (Exception e) {
            log.error("连接节点失败: {}", node.getHexId(), e);
            return false;
        }
    }

    /**
     * 发送消息到指定通道
     * @param channel 目标通道
     * @param message 消息内容（字节数组）
     * @return 是否发送成功
     */
    public boolean sendMessage(Channel channel, byte[] message) {
        if (channel == null || !channel.isActive()) {
            log.error("通道不可用");
            return false;
        }
        
        try {
            log.info("发送消息，长度={}", message.length);
            channel.send(message);
            return true;
        } catch (Exception e) {
            log.error("发送消息失败", e);
            return false;
        }
    }

    /**
     * 获取已连接的节点列表
     */
    public List<NodeInfo> getConnectedNodes() {
        return new ArrayList<>(connectedNodes.values());
    }

    /**
     * 获取当前节点的节点 ID
     */
    public String getNodeId() {
        return p2pConfig != null && p2pConfig.getNodeID() != null 
            ? bytesToHex(p2pConfig.getNodeID()) 
            : null;
    }
    
    /**
     * 将字节数组转换为十六进制字符串
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    /**
     * 获取当前节点的监听地址
     */
    public String getListenAddress() {
        if (p2pConfig == null) {
            return null;
        }
        return p2pConfig.getIp() + ":" + p2pConfig.getPort();
    }

    /**
     * 获取完整的连接信息
     */
    public String getFullConnectInfo() {
        if (p2pConfig == null || p2pConfig.getNodeID() == null) {
            return null;
        }
        
        String nodeId = getNodeId();
        String address = getListenAddress();
        return "NodeID: " + nodeId + ", Address: " + address;
    }

    @PreDestroy
    public void shutdown() {
        if (p2pService != null) {
            try {
                p2pService.close();
                log.info("P2P 节点已关闭");
            } catch (Exception e) {
                log.error("关闭 P2P 节点失败", e);
            }
        }
    }
}
