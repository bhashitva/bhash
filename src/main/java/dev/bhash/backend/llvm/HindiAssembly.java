// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend.llvm;

import dev.bhash.backend.CompilationException;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Hindi view of the native compiler's Intel-syntax x86-64 instruction stream. */
final class HindiAssembly {
    // Literal records can span many kilobytes. A possessive repetition keeps
    // Java's regex engine from recursing once per character.
    private static final String QUOTED = "\"(?:\\\\.|[^\"\\\\])*+\"";
    private static final Pattern QUOTED_OR_COMMENT = Pattern.compile(QUOTED + "|#.*");
    private static final Pattern TOKEN = Pattern.compile(
            QUOTED + "|[a-zA-Z_.$@][a-zA-Z0-9_.$@]*|0[xX][0-9a-fA-F]+|[0-9]+");
    private static final Pattern NUMBERED_SYMBOL = Pattern.compile("(.*?)([0-9]+(?:_[0-9]+)*)");
    private static final Pattern LITERAL_PART = Pattern.compile("\\\\[\\\\\"a-zA-Z]|[a-zA-Z]+");
    private static final Map<String, String> TARGETS = Map.of(
            NativePlatform.WINDOWS_TARGET, "एक्स८६_६४-डब्ल्यू६४-विंडोज़-ग्नू",
            NativePlatform.LINUX_TARGET, "एक्स८६_६४-अज्ञात-लिनक्स-ग्नू");
    private static final Pattern COMMENT_WORD = Pattern.compile("[a-zA-Z]+|[0-9]+");
    private static final String FUNCTION_START = "-- Begin function ";
    private static final Pattern SIZE = Pattern.compile(
            "\\b(byte|word|dword|qword|tbyte|xmmword|ymmword|zmmword)\\s+ptr\\b", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> WIDTHS = Map.of(
            "byte", "8", "word", "16", "dword", "32", "qword", "64", "tbyte", "80",
            "xmmword", "128", "ymmword", "256", "zmmword", "512");
    private final Map<String, String> mnemonics = new HashMap<>();
    private final Map<String, String> registers = new HashMap<>();
    private final Map<String, String> prefixes = new HashMap<>();
    private final Map<String, String> directives = new HashMap<>();
    private final Map<String, String> symbols = new HashMap<>();
    private final Map<String, String> comments = new HashMap<>();

    private HindiAssembly() throws IOException {
        try (var stream = HindiAssembly.class.getResourceAsStream("/dev/bhash/backend/native/hasm.tsv")) {
            if (stream == null) throw new IOException("Missing Hindi assembly vocabulary");
            try (var reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                for (String line; (line = reader.readLine()) != null;) {
                    if (line.startsWith("#") || line.isBlank()) continue;
                    var fields = line.split("\t", 3);
                    var table = switch (fields[0]) {
                        case "op" -> mnemonics;
                        case "reg" -> registers;
                        case "prefix" -> prefixes;
                        case "directive" -> directives;
                        case "symbol" -> symbols;
                        case "comment" -> comments;
                        default -> throw new IOException("Invalid Hindi assembly vocabulary");
                    };
                    table.put(fields[1], fields[2]);
                }
            }
        }
    }

    private static int commentStart(String line) {
        Matcher matcher = QUOTED_OR_COMMENT.matcher(line);
        while (matcher.find()) {
            if (line.charAt(matcher.start()) == '#') return matcher.start();
        }
        return line.length();
    }

    private static String digits(String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length; i++) {
            if (chars[i] >= '0' && chars[i] <= '9') chars[i] = (char) ('०' + chars[i] - '0');
        }
        return new String(chars);
    }

    // Use Hi-Assembly's reversible notation for external names and literal data.
    private static String codes(String text) {
        var codes = new StringJoiner(".");
        text.codePoints().forEach(c -> codes.add(Integer.toString(c)));
        return digits(codes.toString());
    }

    private String symbol(String token) {
        String alias = symbols.get(token);
        if (alias != null) return alias;
        Matcher numbered = NUMBERED_SYMBOL.matcher(token);
        if (numbered.matches() && symbols.containsKey(numbered.group(1)))
            return symbols.get(numbered.group(1)) + digits(numbered.group(2));
        return "चिह्न{" + codes(token) + "}";
    }

    private String literal(String quoted) {
        String body = quoted.substring(1, quoted.length() - 1);
        if (body.startsWith(".L")) return "\"" + translateTokens(body, false) + "\"";
        String encoded = LITERAL_PART.matcher(body).replaceAll(m -> {
            String part = m.group();
            return Matcher.quoteReplacement(Character.isLetter(part.charAt(part.length() - 1))
                    ? "\\{" + codes(part) + "}" : part);
        });
        return "\"" + digits(encoded) + "\"";
    }

    private String translateTokens(String text, boolean directive) {
        return TOKEN.matcher(text).replaceAll(m -> {
            String token = m.group();
            if (token.startsWith("\"")) return Matcher.quoteReplacement(literal(token));
            if (Character.isDigit(token.charAt(0))) {
                if (token.startsWith("0x") || token.startsWith("0X"))
                    token = new BigInteger(token.substring(2), 16).toString();
                return digits(token);
            }
            if (directive && m.start() == 0 && directives.containsKey(token)) return directives.get(token);
            String lower = token.toLowerCase(Locale.ROOT);
            if (registers.containsKey(lower)) return registers.get(lower);
            return symbol(token);
        });
    }

    private String comment(String text) {
        // Clang also repeats symbol declarations and numeric constants as comments.
        if (text.isEmpty() || text.startsWith("@") || text.startsWith("0x")) return "";
        if (text.startsWith(FUNCTION_START)) return "फलन आरंभ " + symbol(text.substring(FUNCTION_START.length()));
        if (text.equals("-- End function")) return "फलन अंत";
        String note = text.replace("=>", "").replace("#", " ").replace("%", "").strip().replaceAll("\\s+", " ");
        return TOKEN.matcher(note).replaceAll(m -> {
            String token = m.group();
            if (token.startsWith("\"")) return Matcher.quoteReplacement(literal(token));
            if (token.startsWith("BB") && token.length() > 2 && Character.isDigit(token.charAt(2)))
                return symbol(".L" + token);
            if (token.startsWith("$") && registers.containsKey(token.substring(1)))
                return registers.get(token.substring(1));
            if (token.startsWith("0x")) return digits(new BigInteger(token.substring(2), 16).toString());
            if (symbols.containsKey(token)) return symbols.get(token);
            return COMMENT_WORD.matcher(token).replaceAll(part -> {
                String word = part.group().toLowerCase(Locale.ROOT);
                if (Character.isDigit(word.charAt(0))) return digits(word);
                return comments.containsKey(word) ? comments.get(word) : symbol(part.group());
            });
        });
    }

    private void translate(BufferedReader input, java.io.BufferedWriter output) throws IOException, CompilationException {
        output.write("; हिंदी-असेंबली एक्स८६-६४ भाष " + TARGETS.get(NativePlatform.target()) + "\n");
        String previous = "";
        int number = 0;
        for (String raw; (raw = input.readLine()) != null;) {
            number++;
            int split = commentStart(raw);
            String line = raw.substring(0, split).strip();
            if (split < raw.length()) {
                String note = comment(raw.substring(split + 1).strip());
                if (!note.isEmpty()) output.write("; " + note + "\n");
            }
            if (line.isEmpty()) continue;
            if (line.endsWith(":")) {
                output.write(translateTokens(line, false) + "\n");
                previous = "";
            } else if (line.startsWith(".") || line.contains(" = ")) {
                // Preserve object metadata, unwind rules, alignment and literal data.
                output.write(";@ " + translateTokens(line, true) + "\n");
            } else {
                String[] parts = line.split("\\s+", 2);
                while (prefixes.containsKey(parts[0]) && parts.length == 2) {
                    output.write(prefixes.get(parts[0]) + " ");
                    parts = parts[1].split("\\s+", 2);
                }
                String op = parts[0];
                if (op.equals("je") || op.equals("jz")) op = previous.equals("cmp") ? "je" : "jz";
                if (op.equals("jne") || op.equals("jnz")) op = previous.equals("cmp") ? "jne" : "jnz";
                String name = mnemonics.get(op);
                if (name == null) throw new CompilationException("Unsupported x86-64 instruction in Hindi assembly at line " + number + ": " + op);
                output.write(name);
                if (parts.length == 2) {
                    output.write(op.equals("movabs") ? " दीर्घ " : " ");
                    String sized = SIZE.matcher(parts[1]).replaceAll(m -> WIDTHS.get(m.group(1).toLowerCase(Locale.ROOT)));
                    output.write(translateTokens(sized, false));
                }
                output.write("\n");
                previous = op;
            }
        }
    }

    static void write(Path assembly, Path destination) throws IOException, CompilationException {
        Files.createDirectories(destination.getParent());
        Path temporary = Files.createTempFile(destination.getParent(), ".bhash-hasm-", ".tmp");
        try {
            try (var input = Files.newBufferedReader(assembly); var output = Files.newBufferedWriter(temporary)) {
                new HindiAssembly().translate(input, output);
            }
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
