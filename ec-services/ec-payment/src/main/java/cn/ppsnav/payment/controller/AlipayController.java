package cn.ppsnav.payment.controller;

import cn.ppsnav.common.core.result.Result;
import cn.ppsnav.payment.model.dto.AlipayCreateOrderDTO;
import cn.ppsnav.payment.model.dto.AlipayRefundDTO;
import cn.ppsnav.payment.model.vo.AlipayCreateOrderVO;
import cn.ppsnav.payment.model.vo.AlipayRefundVO;
import cn.ppsnav.payment.service.AlipayService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/alipay")
@RequiredArgsConstructor
@Tag(name = "支付宝沙箱支付")
public class AlipayController {

    private final AlipayService alipayService;

    @PostMapping("/create-order")
    @Operation(summary = "创建支付宝支付订单", description = "返回支付宝二维码 qrCode 或网页支付参数 orderStr")
    public Result<AlipayCreateOrderVO> createOrder(@Valid @RequestBody AlipayCreateOrderDTO dto) {
        return Result.success(alipayService.createOrder(dto));
    }

    @PostMapping("/notify")
    @Operation(summary = "支付宝异步通知", description = "支付宝回调通知，验签后更新订单状态")
    public String notify(HttpServletRequest request) {
        Map<String, String[]> params = request.getParameterMap();
        return alipayService.notifyPayResult(params);
    }

    @GetMapping("/toSuccess")
    @Operation(summary = "支付宝同步跳转成功页", description = "支付宝支付完成后同步跳转到这里")
    public Result<String> toSuccess(@RequestParam(required = false) String out_trade_no) {
        return Result.success(out_trade_no == null ? "支付成功" : "支付成功，订单号：" + out_trade_no);
    }

    @PostMapping("/refund")
    @Operation(summary = "支付宝退款", description = "发起支付宝退款")
    public Result<AlipayRefundVO> refund(@Valid @RequestBody AlipayRefundDTO dto) {
        return Result.success(alipayService.refund(dto));
    }
}
