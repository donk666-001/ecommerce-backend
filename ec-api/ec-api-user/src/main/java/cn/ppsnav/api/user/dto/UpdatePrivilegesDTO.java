package cn.ppsnav.api.user.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 修改用户权限码请求 DTO（ec-expert 签约后调用，升级普通用户为认证专家）
 */
@Data
@Accessors(chain = true)
public class UpdatePrivilegesDTO {

    /** 要移除的权限码列表，如 [300]（普通用户） */
    private List<Integer> remove;
    /** 要添加的权限码列表，如 [200]（认证专家） */
    private List<Integer> add;
}
