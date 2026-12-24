// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend;

import java.math.BigInteger;
import java.util.regex.Pattern;

final class IntegerLiterals {
    private static final Pattern MAGNITUDE = Pattern.compile("[0-9]+|[०-९]+|0[xX][0-9a-fA-F]+");

    private IntegerLiterals() {}

    static boolean magnitude(String text) {
        return MAGNITUDE.matcher(text).matches();
    }

    static String digits(String input) {
        var result = new StringBuilder();
        for (char c : input.toCharArray()) result.append(c >= '०' && c <= '९' ? (char) ('0' + c - '०') : c);
        return result.toString();
    }

    // Apply the sign before checking the range so the minimum signed value is representable.
    static BigInteger decode(String text) {
        int sign = text.startsWith("-") || text.startsWith("+") ? 1 : 0;
        if (text.regionMatches(true, sign, "0x", 0, 2)) {
            var value = new BigInteger(text.substring(sign + 2), 16);
            return text.startsWith("-") ? value.negate() : value;
        }
        return new BigInteger(digits(text));
    }
}
