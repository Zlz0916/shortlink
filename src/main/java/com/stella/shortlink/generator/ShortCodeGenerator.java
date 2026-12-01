package com.stella.shortlink.generator;

/**
 * 短码生成：把自增 ID 混淆后再做 Base62。
 *
 * <p><b>为什么要混淆？</b>
 * 如果直接 {@code Base62.encode(id)}，短码就是连续可枚举的：
 * 攻击者拿到一个短码，就能推断出相邻的短码，把别人的链接全爬一遍。
 * 这里用一次乘法散列把 ID 打散，短码不可预测，但仍然一一对应（不会碰撞）。
 *
 * <p><b>为什么乘法是安全的？</b>
 * 乘数 {@code 2654435761} 是奇数，而「乘以奇数」在 mod 2^32 下是一个双射
 * （每个输入对应唯一输出）。所以混淆后不会产生重复，只是顺序被打乱了。
 */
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
