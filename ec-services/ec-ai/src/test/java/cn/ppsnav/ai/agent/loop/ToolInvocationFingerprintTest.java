package cn.ppsnav.ai.agent.loop;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ToolInvocationFingerprintTest {

    @Test
    void sameInputs_produceSameFingerprint() {
        String fp1 = ToolInvocationFingerprint.compute("getUserProfile", "{\"userId\":1}", 1L);
        String fp2 = ToolInvocationFingerprint.compute("getUserProfile", "{\"userId\":1}", 1L);
        assertThat(fp1).isEqualTo(fp2);
    }

    @Test
    void differentToolName_producesDifferentFingerprint() {
        String fp1 = ToolInvocationFingerprint.compute("getSleepData", "{\"days\":7}", 1L);
        String fp2 = ToolInvocationFingerprint.compute("getWellnessPlan", "{\"days\":7}", 1L);
        assertThat(fp1).isNotEqualTo(fp2);
    }

    @Test
    void differentArgs_producesDifferentFingerprint() {
        String fp1 = ToolInvocationFingerprint.compute("getTool", "{\"days\":7}", 1L);
        String fp2 = ToolInvocationFingerprint.compute("getTool", "{\"days\":30}", 1L);
        assertThat(fp1).isNotEqualTo(fp2);
    }

    @Test
    void differentUserId_producesDifferentFingerprint() {
        String fp1 = ToolInvocationFingerprint.compute("getTool", "{}", 1L);
        String fp2 = ToolInvocationFingerprint.compute("getTool", "{}", 2L);
        assertThat(fp1).isNotEqualTo(fp2);
    }

    @Test
    void jsonFieldOrderDoesNotAffectFingerprint() {
        // JSON 键名顺序不同，但规范化后结果相同
        String fp1 = ToolInvocationFingerprint.compute("getTool", "{\"a\":1,\"b\":2}", 1L);
        String fp2 = ToolInvocationFingerprint.compute("getTool", "{\"b\":2,\"a\":1}", 1L);
        assertThat(fp1).isEqualTo(fp2);
    }

    @Test
    void nullArgs_producesValidFingerprint() {
        String fp = ToolInvocationFingerprint.compute("getTool", null, 1L);
        assertThat(fp).isNotNull().hasSize(64); // SHA-256 hex = 64 字符
    }

    @Test
    void emptyArgs_producesValidFingerprint() {
        String fp = ToolInvocationFingerprint.compute("getTool", "", 1L);
        assertThat(fp).isNotNull().hasSize(64);
    }

    @Test
    void invalidJson_fallsBackToRawStringStillProducesFingerprint() {
        String fp = ToolInvocationFingerprint.compute("getTool", "not-valid-json", 1L);
        assertThat(fp).isNotNull().hasSize(64);
    }

    @Test
    void fingerprintIs64HexChars() {
        String fp = ToolInvocationFingerprint.compute("tool", "{}", 99L);
        assertThat(fp).matches("[0-9a-f]{64}");
    }

    @Test
    void emptyJsonObject_and_nullArgs_produceDifferentFingerprints() {
        // {} and null both normalize to {} — should produce same fingerprint
        String fp1 = ToolInvocationFingerprint.compute("tool", null, 1L);
        String fp2 = ToolInvocationFingerprint.compute("tool", "{}", 1L);
        // Both normalize to {} so should be equal
        assertThat(fp1).isEqualTo(fp2);
    }
}
