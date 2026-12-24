// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend;

final class TextLiterals {
    private TextLiterals() {}

    static String decode(String raw) {
        var decoded = new StringBuilder();
        for (int i = 1; i < raw.length() - 1; i++) {
            char c = raw.charAt(i);
            if (c != '\\') { decoded.append(c); continue; }
            c = raw.charAt(++i);
            switch (c) {
                case 'n' -> decoded.append('\n');
                case 'r' -> decoded.append('\r');
                case 't' -> decoded.append('\t');
                case '"', '\\' -> decoded.append(c);
                case 'u' -> { decoded.append((char) Integer.parseInt(raw.substring(i + 1, i + 5), 16)); i += 4; }
                default -> throw new IllegalArgumentException("Invalid string escape.");
            }
        }
        return decoded.toString();
    }

    static String encode(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t") + "\"";
    }
}
