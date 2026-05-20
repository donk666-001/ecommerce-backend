package cn.ppsnav.Provider.config.dafaultData;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DefaultRoles {

    ROLE_USER(100, "普通用户"),
    ROLE_EXPERT(200, "专家"),
    ROLE_ADMIN(300, "管理员");

    private final Integer code;
    private final String name;
}