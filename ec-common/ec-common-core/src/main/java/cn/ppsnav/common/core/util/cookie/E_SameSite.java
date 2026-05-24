package cn.ppsnav.common.core.util.cookie;

import cn.ppsnav.common.core.enums.I_EnumBase;

public enum E_SameSite implements I_EnumBase {
    STRICT("Strict"),
    LAX("Lax"),
    NONE("None");

    private final String value;

    E_SameSite(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
