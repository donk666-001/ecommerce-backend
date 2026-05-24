package cn.ppsnav.common.core.util.cookie;


import cn.ppsnav.common.core.enums.I_EnumBase;

public enum E_Cookie implements I_EnumBase {
    /**
     * Access_Cookie
     */
    ACCESS("Access"),
    /**
     * Refresh_Cookie
     */
    REFRESH("Refresh");

    private final String value;

    E_Cookie(String value) {
        this.value = value + "_Cookie";
    }

    @Override
    public String toString() {
        return value;
    }
}
