package cn.ppsnav.ai.agent.loop;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ToolResultCacheTest {

    private ToolResultCache cache;

    @BeforeEach
    void setUp() {
        cache = new ToolResultCache();
    }

    @Test
    void newCache_isEmpty() {
        assertThat(cache.size()).isZero();
    }

    @Test
    void newCache_containsReturnsFalse() {
        assertThat(cache.contains("nonexistent")).isFalse();
    }

    @Test
    void put_then_containsReturnsTrue() {
        cache.put("fp1", "{\"result\":1}");
        assertThat(cache.contains("fp1")).isTrue();
    }

    @Test
    void get_existingKey_returnsValue() {
        cache.put("fp2", "{\"result\":2}");
        Optional<String> value = cache.get("fp2");
        assertThat(value).isPresent().contains("{\"result\":2}");
    }

    @Test
    void get_missingKey_returnsEmpty() {
        Optional<String> value = cache.get("unknown");
        assertThat(value).isEmpty();
    }

    @Test
    void size_tracksMultipleEntries() {
        assertThat(cache.size()).isZero();
        cache.put("fp1", "v1");
        assertThat(cache.size()).isEqualTo(1);
        cache.put("fp2", "v2");
        assertThat(cache.size()).isEqualTo(2);
        cache.put("fp3", "v3");
        assertThat(cache.size()).isEqualTo(3);
    }

    @Test
    void put_overwritesExistingEntry() {
        cache.put("fp1", "original");
        cache.put("fp1", "updated");
        assertThat(cache.get("fp1")).contains("updated");
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void multipleKeys_containsOnlyCheckedKey() {
        cache.put("fp-a", "val-a");
        cache.put("fp-b", "val-b");
        assertThat(cache.contains("fp-a")).isTrue();
        assertThat(cache.contains("fp-b")).isTrue();
        assertThat(cache.contains("fp-c")).isFalse();
    }
}
