package com.stella.shortlink.generator;

/** Base62 编解码：把数字 ID 转成短码。 */
public final class Base62 {

    private static final char[] ALPHABET =
            "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ".toCharArray();

    private static final int BASE = ALPHABET.length;

    private Base62() {
    }

    /** 数字 → 短码。反复取模倒序拼接，最后反转。 */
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

    /** 短码 → 数字。用于排查问题时反查 ID，单元测试也会用到。 */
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
