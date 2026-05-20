package cn.ppsnav.common.core.constant;

public final class CommonConstants {

    private CommonConstants() {}

    public static final String AUTHORIZATION_HEADER = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String USER_ID_HEADER = "X-User-Id";
    public static final String USERNAME_HEADER = "X-Username";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    public static final int LOGIC_DELETE_TRUE = 1;
    public static final int LOGIC_DELETE_FALSE = 0;

    public static final String ROLE_ADMIN = "ROLE_ADMIN";
    public static final String ROLE_USER = "ROLE_USER";
}
