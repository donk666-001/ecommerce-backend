package cn.ppsnav.api.product.dto;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * 客服人员同步 DTO，供用户服务在赋予客服角色时创建/更新客服资料。
 */
@Data
@Accessors(chain = true)
public class CustomerServiceAgentUpsertDTO {

    private Long userId;

    private String username;

    private String nickname;
}
