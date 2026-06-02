package cn.ppsnav.api.content.client;

import cn.ppsnav.api.content.dto.CurrentSolarTermDTO;
import cn.ppsnav.common.core.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

@FeignClient(name = "ec-content", path = "/seasonal-health")
public interface ContentFeignClient {

    @GetMapping("/current")
    Result<CurrentSolarTermDTO> getCurrentSolarTermData();
}
