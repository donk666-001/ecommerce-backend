package cn.ppsnav.Provider.config.dafaultData;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DefaultRoles {

    SUPER_ADMIN("super_admin", "超级管理员", 1, 0L, "拥有系统所有权限", 1),
    ADMIN("admin", "管理员", 1, 0L, "拥有大部分管理权限", 2),
    USER("user", "普通用户", 1, 0L, "基础用户权限", 3),
    GUEST("guest", "访客", 1, 0L, "仅可查看公开信息", 4);

    private final String code;
    private final String name;
    private final Integer type;
    private final Long parentId;
    private final String description;
    private final Integer sortOrder;
}
