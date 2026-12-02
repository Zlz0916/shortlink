package com.stella.shortlink.generator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Base62 编解码测试。
 */
class Base62Test {

    @Test
    @DisplayName("0 和边界值编码正确")
    void encodeBoundaryValues() {
        assertEquals("0", Base62.encode(0));
        assertEquals("9", Base62.encode(9));
        assertEquals("a", Base62.encode(10));
        assertEquals("Z", Base62.encode(61));
        assertEquals("10", Base62.encode(62));
        assertEquals("11", Base62.encode(63));
    }

    @Test
    @DisplayName("编码后再解码能还原原值")
    void decodeIsInverseOfEncode() {
        long[] samples = {0L, 1L, 61L, 62L, 123456L, 1L << 32, Long.MAX_VALUE};
        for (long value : samples) {
            String code = Base62.encode(value);
            assertEquals(value, Base62.decode(code), "round trip failed for " + value);
        }
    }

    @Test
    @DisplayName("负数编码抛异常")
    void negativeValueIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Base62.encode(-1));
    }

    @Test
    @DisplayName("非法字符解码抛异常")
    void invalidCharacterIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Base62.decode("ab-$"));
        assertThrows(IllegalArgumentException.class, () -> Base62.decode(""));
    }

    @Test
    @DisplayName("编码结果只包含 URL 安全字符")
    void encodedValueIsUrlSafe() {
        String code = Base62.encode(9876543210L);
        assertTrue(code.matches("[0-9a-zA-Z]+"), "unexpected characters in " + code);
    }
}
