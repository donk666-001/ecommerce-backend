package cn.ppsnav.common.core.util.cookie;

import lombok.Data;
import lombok.experimental.Accessors;

/**
 * Cookie 数据封装类
 * 用于封装 Cookie 的配置信息，不包含 Web 操作逻辑
 */
@Data
@Accessors(chain = true)
public class Cookie {
    /**
     * 上下文路径
     */
    private String contextPath = "/";
    /**
     * 访问令牌有效期（秒）
     */
    private long accessExp = 60 * 30L;
    /**
     * 刷新令牌有效期（秒）
     */
    private long refreshExp = 60 * 60 * 24 * 2L;

    private String name = "Default_Cookie";
    private String value = "";
    private long maxAge = 1800L; // 30 分钟
    private String domain = "";
    private boolean secure = true;
    private boolean httpOnly = true;
    private E_SameSite sameSite = E_SameSite.LAX;

    public Cookie setName(String name) {
        this.name = name;
        return this;
    }

    public Cookie setValue(String value) {
        this.value = value;
        return this;
    }


}
