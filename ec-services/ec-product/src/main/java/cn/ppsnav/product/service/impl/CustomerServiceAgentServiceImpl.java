package cn.ppsnav.product.service.impl;

import cn.ppsnav.api.product.dto.CustomerServiceAgentUpsertDTO;
import cn.ppsnav.common.core.exception.BusinessException;
import cn.ppsnav.product.mapper.CustomerServiceAgentMapper;
import cn.ppsnav.product.model.entity.CustomerServiceAgent;
import cn.ppsnav.product.model.enums.AgentRole;
import cn.ppsnav.product.model.enums.AgentStatus;
import cn.ppsnav.product.service.CustomerServiceAgentService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

/**
 * 客服人员资料服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerServiceAgentServiceImpl implements CustomerServiceAgentService {

    private final CustomerServiceAgentMapper agentMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertFromUserRole(CustomerServiceAgentUpsertDTO dto) {
        if (dto == null || dto.getUserId() == null) {
            throw new BusinessException(400, "客服用户ID不能为空");
        }

        String agentName = resolveAgentName(dto);
        CustomerServiceAgent existing = agentMapper.selectOne(
                new LambdaQueryWrapper<CustomerServiceAgent>()
                        .eq(CustomerServiceAgent::getUserId, dto.getUserId())
                        .last("LIMIT 1"));

        if (existing == null) {
            CustomerServiceAgent agent = new CustomerServiceAgent();
            agent.setUserId(dto.getUserId());
            agent.setAgentName(agentName);
            agent.setRole(AgentRole.PRESALE);
            agent.setStatus(AgentStatus.OFF);
            agent.setMaxSessions(5);
            agent.setCurrentSessions(0);
            agent.setTodayServed(0);
            agent.setTodayMessages(0);
            agent.setAvgFirstResponse(BigDecimal.ZERO);
            agentMapper.insert(agent);
            log.info("已创建客服资料 userId={}, agentName={}", dto.getUserId(), agentName);
            return;
        }

        if (!agentName.equals(existing.getAgentName())) {
            existing.setAgentName(agentName);
            agentMapper.updateById(existing);
            log.info("已更新客服资料名称 userId={}, agentName={}", dto.getUserId(), agentName);
        }
    }

    private String resolveAgentName(CustomerServiceAgentUpsertDTO dto) {
        if (dto.getNickname() != null && !dto.getNickname().isBlank()) {
            return dto.getNickname().trim();
        }
        if (dto.getUsername() != null && !dto.getUsername().isBlank()) {
            return dto.getUsername().trim();
        }
        return "客服" + dto.getUserId();
    }
}
