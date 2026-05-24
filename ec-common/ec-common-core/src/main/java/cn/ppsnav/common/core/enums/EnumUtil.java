package cn.ppsnav.common.core.enums;

import java.util.Arrays;

public class EnumUtil {
    /**
     * 通用方法：判断字符串是否为指定枚举类型的值（通过 getValue() 比较）
     * 适用于实现了 IEnumBase 接口的枚举
     *
     * @param enumClass 枚举类的 Class 对象
     * @param value     要检查的字符串值
     * @param <E>       枚举类型，必须实现 IEnumBase 接口
     * @return 如果是指定枚举类型的值返回 true，否则返回 false
     */
    public static <E extends Enum<E> & I_EnumBase> boolean containsValue(Class<E> enumClass, String value) {
        return Arrays.stream(enumClass.getEnumConstants())
                .map(I_EnumBase::toString)
                .anyMatch(unitValue -> unitValue.equals(value));
    }

    /**
     * 根据枚举值返回枚举标记
     */
    public static <E extends Enum<E> & I_EnumBase> E getEnumByValue(Class<E> enumClass, String value) {
        return Arrays.stream(enumClass.getEnumConstants())
                .filter(unit -> unit.toString().equals(value))
                .findFirst()
                .orElse(null);
    }

    /**
     * 获取指定枚举对象的所有值
     */
    public static <E extends Object & I_EnumBase> String[] getValues(Class<E> enumClass) {
        return Arrays.stream(enumClass.getEnumConstants())
                .map(I_EnumBase::toString)
                .toArray(String[]::new);
    }

    /**
     * 根据枚举索引返回枚举标记
     */
    public static <E extends Object & I_EnumBase> E getEnumByOrdinal(Class<E> enumClass, int ordinal) {
        return enumClass.getEnumConstants()[ordinal];
    }
}
