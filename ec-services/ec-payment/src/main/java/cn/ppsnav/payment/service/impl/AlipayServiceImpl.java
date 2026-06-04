package cn.ppsnav.payment.service.impl;

import cn.ppsnav.payment.client.ProductOrderFeignClient;
import cn.ppsnav.payment.config.AlipayProperties;
import cn.ppsnav.payment.model.dto.AlipayCreateOrderDTO;
import cn.ppsnav.payment.model.dto.AlipayRefundDTO;
import cn.ppsnav.payment.model.vo.AlipayCreateOrderVO;
import cn.ppsnav.payment.model.vo.AlipayRefundVO;
import cn.ppsnav.payment.service.AlipayService;
import cn.ppsnav.payment.service.PaymentOrderService;
import com.alipay.api.AlipayApiException;
import com.alipay.api.AlipayClient;
import com.alipay.api.domain.AlipayTradePagePayModel;
import com.alipay.api.domain.AlipayTradePrecreateModel;
import com.alipay.api.domain.AlipayTradeRefundModel;
import com.alipay.api.request.AlipayTradePagePayRequest;
import com.alipay.api.request.AlipayTradePrecreateRequest;
import com.alipay.api.request.AlipayTradeRefundRequest;
import com.alipay.api.response.AlipayTradeRefundResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.StringJoiner;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlipayServiceImpl implements AlipayService {

    private final AlipayClient alipayClient;
    private final AlipayProperties alipayProperties;
    private final PaymentOrderService paymentOrderService;
    private final ProductOrderFeignClient productOrderFeignClient;

    @Override
    public AlipayCreateOrderVO createOrder(AlipayCreateOrderDTO dto) {
        paymentOrderService.create(new cn.ppsnav.payment.model.dto.PaymentOrderCreateDTO() {{
            setBusinessOrderNo(dto.getBusinessOrderNo());
            setOutTradeNo(dto.getOutTradeNo());
            setSubject(dto.getSubject());
            setTotalAmountFen(dto.getTotalAmountFen());
            setBody(dto.getBody());
        }});

        try {
            if (Boolean.TRUE.equals(dto.getQrPay())) {
                AlipayTradePrecreateRequest request = new AlipayTradePrecreateRequest();
                request.setNotifyUrl(alipayProperties.getNotifyUrl());

                AlipayTradePrecreateModel model = new AlipayTradePrecreateModel();
                model.setOutTradeNo(dto.getOutTradeNo());
                model.setTotalAmount(formatAmount(dto.getTotalAmountFen()));
                model.setSubject(dto.getSubject());
                if (StringUtils.hasText(dto.getBody())) {
                    model.setBody(dto.getBody());
                }
                model.setTimeoutExpress("30m");
                request.setBizModel(model);

                String qrCode = alipayClient.execute(request).getQrCode();
                return AlipayCreateOrderVO.builder()
                        .outTradeNo(dto.getOutTradeNo())
                        .qrCode(qrCode)
                        .build();
            }

            AlipayTradePagePayRequest request = new AlipayTradePagePayRequest();
            request.setNotifyUrl(alipayProperties.getNotifyUrl());
            request.setReturnUrl(alipayProperties.getReturnUrl());

            AlipayTradePagePayModel model = new AlipayTradePagePayModel();
            model.setOutTradeNo(dto.getOutTradeNo());
            model.setTotalAmount(formatAmount(dto.getTotalAmountFen()));
            model.setSubject(dto.getSubject());
            if (StringUtils.hasText(dto.getBody())) {
                model.setBody(dto.getBody());
            }
            model.setProductCode("FAST_INSTANT_TRADE_PAY");
            request.setBizModel(model);

            String orderStr = alipayClient.pageExecute(request).getBody();
            return AlipayCreateOrderVO.builder()
                    .outTradeNo(dto.getOutTradeNo())
                    .orderStr(orderStr)
                    .build();
        } catch (AlipayApiException e) {
            throw new IllegalStateException("创建支付宝订单失败: " + e.getMessage(), e);
        }
    }

    @Override
    @Transactional
    public String notifyPayResult(Map<String, String[]> params) {
        Map<String, String> flatParams = flatten(params);
        flatParams.remove("sign");
        flatParams.remove("sign_type");

        String outTradeNo = flatParams.get("out_trade_no");
        String tradeNo = flatParams.get("trade_no");
        String tradeStatus = flatParams.get("trade_status");

        if (!StringUtils.hasText(outTradeNo) || !StringUtils.hasText(tradeStatus)) {
            log.warn("支付宝异步通知参数缺失，params={}", toRawPayload(params));
            return "failure";
        }

        if (paymentOrderService.isPaid(outTradeNo)) {
            log.info("支付宝异步通知幂等命中，订单已处理，outTradeNo={}, tradeNo={}", outTradeNo, tradeNo);
            return "success";
        }

        if ("TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus)) {
            paymentOrderService.markPaid(outTradeNo, tradeNo, toRawPayload(params));
            try {
                String orderNo = paymentOrderService.findByOutTradeNo(outTradeNo).getBusinessOrderNo();
                productOrderFeignClient.markOrderPaid(orderNo, tradeNo, 2);
                log.info("已通知订单服务更新支付状态，orderNo={}", orderNo);
            } catch (Exception ex) {
                log.error("通知订单服务更新支付状态失败，outTradeNo={}", outTradeNo, ex);
            }
            log.info("支付宝异步通知处理成功，订单已更新为已支付，outTradeNo={}, tradeNo={}, tradeStatus={}", outTradeNo, tradeNo, tradeStatus);
        } else {
            log.info("支付宝异步通知收到非成功状态，忽略更新，outTradeNo={}, tradeStatus={}", outTradeNo, tradeStatus);
        }
        return "success";
    }

    @Override
    @Transactional
    public AlipayRefundVO refund(AlipayRefundDTO dto) {
        try {
            AlipayTradeRefundRequest request = new AlipayTradeRefundRequest();
            AlipayTradeRefundModel model = new AlipayTradeRefundModel();
            model.setOutTradeNo(dto.getOutTradeNo());
            model.setRefundAmount(formatAmount(dto.getRefundAmountFen()));
            model.setRefundReason(StringUtils.hasText(dto.getReason()) ? dto.getReason() : "用户申请退款");
            model.setOutRequestNo(dto.getRefundRequestNo());
            request.setBizModel(model);

            AlipayTradeRefundResponse response = alipayClient.execute(request);
            boolean success = response != null && response.isSuccess();
            if (success) {
                paymentOrderService.markRefunded(dto.getOutTradeNo());
            }
            return AlipayRefundVO.builder()
                    .outTradeNo(dto.getOutTradeNo())
                    .refundRequestNo(dto.getRefundRequestNo())
                    .refundAmountFen(dto.getRefundAmountFen())
                    .success(success)
                    .rawResult(response == null ? null : response.getBody())
                    .build();
        } catch (AlipayApiException e) {
            throw new IllegalStateException("支付宝退款失败: " + e.getMessage(), e);
        }
    }

    private String formatAmount(Long fen) {
        return BigDecimal.valueOf(fen).divide(BigDecimal.valueOf(100)).toPlainString();
    }

    private Map<String, String> flatten(Map<String, String[]> params) {
        Map<String, String> flat = new HashMap<>();
        if (params == null) {
            return flat;
        }
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            if (entry.getValue() != null && entry.getValue().length > 0) {
                flat.put(entry.getKey(), entry.getValue()[0]);
            }
        }
        return flat;
    }

    private String toRawPayload(Map<String, String[]> params) {
        if (params == null || params.isEmpty()) return null;
        StringJoiner joiner = new StringJoiner("&");
        for (Map.Entry<String, String[]> entry : params.entrySet()) {
            if (entry.getValue() != null && entry.getValue().length > 0) {
                joiner.add(entry.getKey() + "=" + entry.getValue()[0]);
            }
        }
        return joiner.toString();
    }
}
