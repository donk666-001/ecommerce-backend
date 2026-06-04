package cn.ppsnav.product.service;

import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;

/**
 * 客服人员资料服务。
 */
public interface CustomerServiceAgentService {

    void upsertFromUserRole(CustomerServiceAgentUpsertDTO dto);
}
