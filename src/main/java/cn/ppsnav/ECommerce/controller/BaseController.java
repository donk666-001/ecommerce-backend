package cn.ppsnav.ECommerce.controller;

import cn.ppsnav.ECommerce.model.P2PMessageRequest;
import cn.ppsnav.ECommerce.service.P2PService;
import cn.ppsnav.backend.transport.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("api")
@Tag(name = "基础服务", description = "包含服务检测与注册等分布式基础功能")
public class BaseController {
    private static final Logger log = LoggerFactory.getLogger(BaseController.class);

    @Autowired
    private P2PService p2pService;

    @GetMapping("checkStart")
    @Operation(summary = "主服务状态检测", description = "检测主服务是否正常启动")
    public Response.Stream<Object> sayHello() {
        log.info("有客户端访问");
        return Response.success().setMessage("服务运行中").setData(new HashMap<>());
    }

    @GetMapping("register/server")
    @Operation(summary = "服务注册", description = "将分布式服务注册到主服务系统中")
    public Response.Stream<Object> registerServer(@RequestParam String serverName, @RequestParam String host, @RequestParam int port) {
        System.out.printf("服务名%s", serverName);
        return Response.success().setMessage("服务注册成功");
    }

    @PostMapping("send/p2p")
    @Operation(summary = "发送P2P消息", description = "通过 libp2p 发送消息给指定节点")
    public Response.Stream<Object> sendP2PMessage(@RequestBody P2PMessageRequest request) {
        try {
            log.info("发送P2P消息 - 目标: {}, 消息: {}", request.getTargetPeerId(), request.getMessage());
            
            boolean success;
            if (request.getMultiaddr() != null && !request.getMultiaddr().isEmpty()) {
                // 解析多地址格式: /ip4/192.168.1.100/tcp/9091
                String[] parts = request.getMultiaddr().split("/");
                String host = null;
                int port = 9091; // 默认端口
                
                for (int i = 0; i < parts.length; i++) {
                    if ("ip4".equals(parts[i]) || "ip6".equals(parts[i])) {
                        if (i + 1 < parts.length) {
                            host = parts[i + 1];
                        }
                    } else if ("tcp".equals(parts[i])) {
                        if (i + 1 < parts.length) {
                            try {
                                port = Integer.parseInt(parts[i + 1]);
                            } catch (NumberFormatException e) {
                                log.error("解析端口失败", e);
                            }
                        }
                    }
                }
                
                if (host != null) {
                    // 先连接到目标节点
                    success = p2pService.connectToPeer(host, port);
                    if (success) {
                        // TODO: 实现基于 Channel 的消息发送
                        log.warn("消息发送功能需要通过 Channel 实现");
                        success = false;
                    }
                } else {
                    log.error("无法解析主机地址: {}", request.getMultiaddr());
                    success = false;
                }
            } else {
                // TODO: 实现基于节点ID的消息发送
                log.warn("消息发送功能需要通过 Channel 实现");
                success = false;
            }
            
            if (success) {
                return Response.success().setMessage("P2P消息发送成功");
            } else {
                return Response.error().setMessage("P2P消息发送失败（需要实现自定义协议）");
            }
        } catch (Exception e) {
            log.error("发送P2P消息失败", e);
            return Response.error().setMessage("发送失败: " + e.getMessage());
        }
    }

    @GetMapping("p2p/status")
    @Operation(summary = "获取P2P节点状态", description = "获取当前节点的 Peer ID 和监听地址")
    public Response.Stream<Object> getP2PStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("nodeId", p2pService.getNodeId());
        status.put("listenAddress", p2pService.getListenAddress());
        status.put("fullConnectInfo", p2pService.getFullConnectInfo());
        
        return Response.success()
            .setMessage("获取P2P状态成功")
            .setData(status);
    }

    @GetMapping("p2p/peers")
    @Operation(summary = "获取已连接的P2P节点列表", description = "获取所有已连接的节点信息")
    public Response.Stream<Object> getConnectedPeers() {
        List<P2PService.NodeInfo> peers = p2pService.getConnectedNodes();
        
        Map<String, Object> result = new HashMap<>();
        result.put("count", peers.size());
        result.put("peers", peers);
        
        return Response.success()
            .setMessage("获取节点列表成功")
            .setData(result);
    }

    @PostMapping("p2p/connect")
    @Operation(summary = "连接到P2P节点", description = "通过地址连接到指定的P2P节点")
    public Response.Stream<Object> connectToPeer(@RequestBody Map<String, String> request) {
        String multiaddr = request.get("multiaddr");
        
        if (multiaddr == null || multiaddr.isEmpty()) {
            return Response.error().setMessage("请提供有效的多地址");
        }
        
        try {
            log.info("尝试连接到节点: {}", multiaddr);
            
            // 解析多地址格式: /ip4/192.168.1.100/tcp/9091
            String[] parts = multiaddr.split("/");
            String host = null;
            int port = 9091; // 默认端口
            
            for (int i = 0; i < parts.length; i++) {
                if ("ip4".equals(parts[i]) || "ip6".equals(parts[i])) {
                    if (i + 1 < parts.length) {
                        host = parts[i + 1];
                    }
                } else if ("tcp".equals(parts[i])) {
                    if (i + 1 < parts.length) {
                        try {
                            port = Integer.parseInt(parts[i + 1]);
                        } catch (NumberFormatException e) {
                            log.error("解析端口失败", e);
                        }
                    }
                }
            }
            
            if (host != null) {
                boolean success = p2pService.connectToPeer(host, port);
                
                if (success) {
                    return Response.success().setMessage("连接成功");
                } else {
                    return Response.error().setMessage("连接失败");
                }
            } else {
                return Response.error().setMessage("无法解析主机地址");
            }
        } catch (Exception e) {
            log.error("连接节点失败", e);
            return Response.error().setMessage("连接失败: " + e.getMessage());
        }
    }

    @GetMapping("p2p/discover")
    @Operation(summary = "发现P2P节点", description = "获取可用于分享给他人的完整连接地址")
    public Response.Stream<Object> discoverPeers() {
        String fullInfo = p2pService.getFullConnectInfo();
        
        Map<String, Object> discovery = new HashMap<>();
        discovery.put("yourNodeId", p2pService.getNodeId());
        discovery.put("yourListenAddress", p2pService.getListenAddress());
        discovery.put("yourFullInfo", fullInfo);
        discovery.put("instruction", "将此地址信息分享给其他节点，他们可以通过 /api/p2p/connect 接口连接到你");
        
        return Response.success()
            .setMessage("获取发现信息成功")
            .setData(discovery);
    }

    @GetMapping("redirect/ipv6")
    @Operation(summary = "重定向到IPv6地址", description = "将请求重定向到IPv6链路本地地址")
    public void redirectToIPv6(HttpServletResponse response) throws IOException {
        // 【ShadowAbyss】：MacOS-宿舍-ipv6
//        String ipv6Url = "http://[fe80::1c75:c3fa:3c91:8b62]:3000/api/checkStart";
        // 【ShadowAbyss】：MacOS-实II-201-ipv6
        String ipv6Url = "http://[fe80::ceb:3930:1894:c627%en1]:3000/api/checkStart";
        System.out.printf("重定向到 checkStart 接口：%s", ipv6Url);
        response.sendRedirect(ipv6Url);
    }
}
