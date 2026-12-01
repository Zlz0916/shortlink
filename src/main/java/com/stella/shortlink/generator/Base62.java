package com.stella.shortlink.generator;

/**
 * Base62 编解码：把数字 ID 转成短码。
 *
 * <p>为什么是 62 进制？因为字符集是 10 个数字 + 26 个小写 + 26 个大写，共 62 个，
 * 全部是 URL 安全字符。为什么不用 Base64？因为 Base64 的 {@code +} 和 {@code /}
 * 出现在 URL 里需要转义，短码会变难看。
 *
 * <p>长度估算：62^4 ≈ 1477 万，62^5 ≈ 9.16 亿，62^6 ≈ 568 亿。
 * 本项目用 5-6 位，够用很久，且不容易被枚举。
 */
public final class Base62 {

    private static final char[] ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private static final int BASE = ALPHABET.length;

    private Base62() {
    }

    /**
     * 数字 → 短码。反复取模倒序拼接，最后反转。
     */
    public static String encode(long value) {
        if (value < 0) {
            throw new IllegalArgumentException("Base62 只能编码非负数: " + value);
        }
        if (value == 0) {
            return String.valueOf(ALPHABET[0]);
        }
        StringBuilder sb = new StringBuilder(9);
        long remaining = value;
        while (remaining > 0) {
            sb.append(ALPHABET[(int) (remaining % BASE)]);
            remaining /= BASE;
        }
        return sb.reverse().toString();
    }

    /**
     * 短码 → 数字。用于排查问题时反查 ID，单元测试也会用到。
     */
    public static long decode(String code) {
        if (code == null || code.isEmpty()) {
            throw new IllegalArgumentException("短码不能为空");
        }
        long value = 0L;
        for (int i = 0; i < code.length(); i++) {
            int index = indexOf(code.charAt(i));
            if (index < 0) {
                throw new IllegalArgumentException("短码包含非法字符: " + code.charAt(i));
            }
            value = value * BASE + index;
        }
        return value;
    }

    private static int indexOf(char c) {
        for (int i = 0; i < ALPHABET.length; i++) {
            if (ALPHABET[i] == c) {
                return i;
            }
        }
        return -1;
    }
}
