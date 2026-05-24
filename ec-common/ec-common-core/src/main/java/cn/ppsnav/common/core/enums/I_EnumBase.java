package cn.ppsnav.common.core.enums;

public interface I_EnumBase {
    /**
     * 值的默认打印样式
     *
     * @return 枚举值
     */
    @Override
    String toString();

    /**
     * 获取枚举索引
     *
     * @return 枚举索引
     */
    int ordinal();
}
