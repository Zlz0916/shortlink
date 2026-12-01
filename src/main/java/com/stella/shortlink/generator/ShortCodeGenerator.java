package com.stella.shortlink.generator;

/** 短码生成：把自增 ID 混淆后再做 Base62。 */
public final class ShortCodeGenerator {

    /** Knuth 乘法散列常数 (2^32 × 0.618...) */
    private static final long SALT = 2654435761L;

    /** 只保留低 32 位，让短码稳定在 6 位以内 */
    private static final long MASK = 0xFFFFFFFFL;

    private ShortCodeGenerator() {
    }

    public static String generate(long id) {
        long mixed = (id * SALT) & MASK;
        return Base62.encode(mixed);
    }
}
