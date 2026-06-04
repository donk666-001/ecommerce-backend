package cn.ppsnav.payment.config;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "alipay")
public class AlipayProperties {

    /**
     * 沙箱网关地址
     */
    private String gatewayUrl = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";

    @NotBlank(message = "alipay.app-id 不能为空")
    private String appId;

    @NotBlank(message = "alipay.private-key 不能为空")
    private String privateKey;

    @NotBlank(message = "alipay.alipay-public-key 不能为空")
    private String alipayPublicKey;

    /**
     * 页面支付同步返回地址
     */
    private String returnUrl;

    /**
     * 异步通知地址
     */
    private String notifyUrl;
}
