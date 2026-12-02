package com.stella.shortlink.generator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 短码生成测试：验证唯一性、长度与确定性。
 */
class ShortCodeGeneratorTest {

    private static final int SAMPLE_SIZE = 20_000;

    @Test
    @DisplayName("连续 ID 生成的短码两两不同")
    void codesAreUniqueForSequentialIds() {
        Set<String> codes = new HashSet<>(SAMPLE_SIZE * 2);
        for (long id = 1; id <= SAMPLE_SIZE; id++) {
            String code = ShortCodeGenerator.generate(id);
            assertTrue(codes.add(code), "duplicated code at id=" + id + ": " + code);
        }
        assertEquals(SAMPLE_SIZE, codes.size());
    }

    @Test
    @DisplayName("短码长度不超过 6 位且只含 URL 安全字符")
    void codeLengthIsBounded() {
        for (long id = 1; id <= 1_000; id++) {
            String code = ShortCodeGenerator.generate(id);
            assertTrue(code.length() <= 6, "code too long: " + code);
            assertTrue(code.matches("[0-9a-zA-Z]+"), "illegal characters: " + code);
        }
    }

    @Test
    @DisplayName("同一个 ID 生成结果稳定")
    void generationIsDeterministic() {
        for (long id : new long[]{1L, 42L, 123456L}) {
            assertEquals(ShortCodeGenerator.generate(id), ShortCodeGenerator.generate(id));
        }
    }

    @Test
    @DisplayName("顺序 ID 的短码不是递增的（避免被顺推）")
    void sequentialIdsDoNotProduceSequentialCodes() {
        int ascending = 0;
        for (long id = 1; id < 100; id++) {
            long a = Base62.decode(ShortCodeGenerator.generate(id));
            long b = Base62.decode(ShortCodeGenerator.generate(id + 1));
            if (b == a + 1) {
                ascending++;
            }
        }
        assertTrue(ascending < 5, "too many predictable neighbours: " + ascending);
    }
}
