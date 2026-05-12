package cn.ppsnav.ECommerce.model;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * P2P 消息请求模型
 */
@Schema(description = "P2P 消息请求")
public class P2PMessageRequest {
    
    @Schema(description = "目标节点的 Peer ID", example = "QmPeerId...")
    private String targetPeerId;
    
    @Schema(description = "目标节点的多地址", example = "/ip4/192.168.1.100/tcp/9091/p2p/QmPeerId")
    private String multiaddr;
    
    @Schema(description = "消息内容", example = "Hello P2P!")
    private String message;

    public P2PMessageRequest() {
    }

    public P2PMessageRequest(String targetPeerId, String message) {
        this.targetPeerId = targetPeerId;
        this.message = message;
    }

    public P2PMessageRequest(String multiaddr, String message, boolean useMultiaddr) {
        this.multiaddr = multiaddr;
        this.message = message;
    }

    // Getters and Setters
    public String getTargetPeerId() { return targetPeerId; }
    public void setTargetPeerId(String targetPeerId) { this.targetPeerId = targetPeerId; }
    
    public String getMultiaddr() { return multiaddr; }
    public void setMultiaddr(String multiaddr) { this.multiaddr = multiaddr; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
}
