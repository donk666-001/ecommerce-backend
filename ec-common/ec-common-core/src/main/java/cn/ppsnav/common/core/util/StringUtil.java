package cn.ppsnav.common.core.util;

public class StringUtil {
    /**
     * 去掉字符串首尾的一个字符
     * 会进行去首尾空格
     */
    public static String trimInclusive(String src) {
        return src.trim().substring(1, src.length() - 1);
    }
}
