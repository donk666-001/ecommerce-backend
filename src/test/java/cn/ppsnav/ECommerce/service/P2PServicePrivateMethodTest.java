package cn.ppsnav.ECommerce.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * P2PService 私有方法单元测试
 * 通过反射测试私有方法 bytesToHex
 */
class P2PServicePrivateMethodTest {

    /**
     * 通过反射调用私有方法 bytesToHex
     */
    private String invokeBytesToHex(byte[] bytes) throws Exception {
        P2PService p2pService = new P2PService();
        Method method = P2PService.class.getDeclaredMethod("bytesToHex", byte[].class);
        method.setAccessible(true);
        return (String) method.invoke(p2pService, bytes);
    }

    @Test
    @DisplayName("测试 bytesToHex - 空数组")
    void testBytesToHexEmptyArray() throws Exception {
        byte[] empty = new byte[0];
        String result = invokeBytesToHex(empty);
        
        assertEquals("", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 单字节")
    void testBytesToHexSingleByte() throws Exception {
        byte[] single = {0x1A};
        String result = invokeBytesToHex(single);
        
        assertEquals("1a", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 多字节")
    void testBytesToHexMultipleBytes() throws Exception {
        byte[] multiple = {0x01, 0x02, 0x03, 0x0F, 0x10, (byte) 0xFF};
        String result = invokeBytesToHex(multiple);
        
        assertEquals("0102030f10ff", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 全零字节")
    void testBytesToHexAllZeros() throws Exception {
        byte[] zeros = {0x00, 0x00, 0x00};
        String result = invokeBytesToHex(zeros);
        
        assertEquals("000000", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 全FF字节")
    void testBytesToHexAllFF() throws Exception {
        byte[] allFF = {(byte) 0xFF, (byte) 0xFF, (byte) 0xFF};
        String result = invokeBytesToHex(allFF);
        
        assertEquals("ffffff", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 负数字节")
    void testBytesToHexNegativeBytes() throws Exception {
        // Java 中 byte 是有符号的，-1 等同于 0xFF
        byte[] negative = {-1, -2, -128};
        String result = invokeBytesToHex(negative);
        
        assertEquals("fffe80", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 32字节（节点ID长度）")
    void testBytesToHexNodeIdLength() throws Exception {
        byte[] nodeId = new byte[32];
        SecureRandom random = new SecureRandom();
        random.nextBytes(nodeId);
        
        String result = invokeBytesToHex(nodeId);
        
        assertNotNull(result);
        assertEquals(64, result.length(), "32字节应该转换为64个十六进制字符");
        assertTrue(result.matches("[0-9a-f]+"), "结果应该是小写十六进制字符串");
    }

    @Test
    @DisplayName("测试 bytesToHex - 大小写一致性")
    void testBytesToHexCaseConsistency() throws Exception {
        byte[] data = {(byte) 0x0A, (byte) 0x0B, (byte) 0x0C, (byte) 0x0D, (byte) 0x0E, (byte) 0x0F};
        String result = invokeBytesToHex(data);
        
        // 验证所有字符都是小写
        assertEquals(result, result.toLowerCase());
        assertEquals("0a0b0c0d0e0f", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 边界值")
    void testBytesToHexBoundaryValues() throws Exception {
        byte[] boundary = {
            Byte.MIN_VALUE,  // -128 = 0x80
            -1,              // -1 = 0xFF
            0,               // 0 = 0x00
            1,               // 1 = 0x01
            Byte.MAX_VALUE   // 127 = 0x7F
        };
        String result = invokeBytesToHex(boundary);
        
        assertEquals("80ff00017f", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 可预测的数据")
    void testBytesToHexPredictableData() throws Exception {
        // 使用可预测的数据进行测试
        byte[] predictable = new byte[16];
        for (int i = 0; i < predictable.length; i++) {
            predictable[i] = (byte) i;
        }
        
        String result = invokeBytesToHex(predictable);
        
        assertEquals("000102030405060708090a0b0c0d0e0f", result);
    }

    @Test
    @DisplayName("测试 bytesToHex - 大数组性能")
    void testBytesToHexLargeArray() throws Exception {
        byte[] large = new byte[1024];
        SecureRandom random = new SecureRandom();
        random.nextBytes(large);
        
        long startTime = System.currentTimeMillis();
        String result = invokeBytesToHex(large);
        long endTime = System.currentTimeMillis();
        
        assertNotNull(result);
        assertEquals(2048, result.length());
        assertTrue(endTime - startTime < 100, "转换应该在 100ms 内完成");
    }

    @Test
    @DisplayName("测试 bytesToHex - null 输入处理")
    void testBytesToHexNullInput() throws Exception {
        assertThrows(Exception.class, () -> {
            invokeBytesToHex(null);
        });
    }

    @Test
    @DisplayName("测试 bytesToHex - 重复调用一致性")
    void testBytesToHexConsistency() throws Exception {
        byte[] data = {(byte) 0x12, (byte) 0x34, (byte) 0x56, (byte) 0x78};
        
        String result1 = invokeBytesToHex(data);
        String result2 = invokeBytesToHex(data);
        String result3 = invokeBytesToHex(data);
        
        assertEquals(result1, result2);
        assertEquals(result2, result3);
        assertEquals("12345678", result1);
    }
}
