package cn.ppsnav.user.util;

import cn.ppsnav.common.core.util.cookie.E_Cookie;
import cn.ppsnav.common.core.util.cookie.E_SameSite;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.experimental.Accessors;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Objects;

@Data
@Accessors(chain = true)
public class CookieUtil {
    private HttpServletResponse response;
    private String path;
    /**
     * 单位：s
     */
    private long accessExp;
    /**
     * 单位：s
     */
    private long refreshExp;
    private String name;
    private String value;
    /**
     * 单位：s
     */
    private long maxAge;
    private String domain;
    private boolean secure;
    private boolean httpOnly;
    private E_SameSite sameSite;

    public CookieUtil setAccessCookie() {
        ResponseCookie responseCookie = ResponseCookie.from(E_Cookie.ACCESS.toString(), value).path(path).maxAge(accessExp).domain(domain).secure(secure).httpOnly(httpOnly).sameSite(sameSite.toString()).build();
        response.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());
        return this;
    }

    public CookieUtil setRefreshCookie() {
        ResponseCookie responseCookie = ResponseCookie.from(E_Cookie.REFRESH.toString(), value).path(path).maxAge(refreshExp).domain(domain).secure(secure).httpOnly(httpOnly).sameSite(sameSite.toString()).build();
        response.addHeader(HttpHeaders.SET_COOKIE, responseCookie.toString());
        return this;
    }

    public static Long getUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (Objects.nonNull(authentication) && Objects.nonNull(authentication.getPrincipal())) {
            try {
                return Long.parseLong(authentication.getPrincipal().toString());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    /**
     * 从当前请求中获取指定 Cookie 的值
     */
    public static String getCookieValue(String name) {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (name.equals(cookie.getName())) {
                    return cookie.getValue();
                }
            }
        }
        return null;
    }
}
