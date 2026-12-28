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
    private static final Pattern SIZE = Pattern.compile(
            "\\b(byte|word|dword|qword|tbyte|xmmword|ymmword|zmmword)\\s+ptr\\b", Pattern.CASE_INSENSITIVE);
    private static final Map<String, String> WIDTHS = Map.of(
            "byte", "8", "word", "16", "dword", "32", "qword", "64", "tbyte", "80",
            "xmmword", "128", "ymmword", "256", "zmmword", "512");
    private final Map<String, String> mnemonics = new HashMap<>();
    private final Map<String, String> registers = new HashMap<>();
    private final Map<String, String> prefixes = new HashMap<>();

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
                        default -> throw new IOException("Invalid Hindi assembly vocabulary");
                    };
                    table.put(fields[1], fields[2]);
                }
            }
        }
    }

    private static String withoutComment(String line) {
        Matcher matcher = QUOTED_OR_COMMENT.matcher(line);
        while (matcher.find()) {
            if (line.charAt(matcher.start()) == '#') return line.substring(0, matcher.start()).strip();
        }
        return line.strip();
    }

    private String operands(String text) {
        String sized = SIZE.matcher(text).replaceAll(m -> WIDTHS.get(m.group(1).toLowerCase(Locale.ROOT)));
        return TOKEN.matcher(sized).replaceAll(m -> {
            String token = m.group();
            if (Character.isDigit(token.charAt(0))) {
                if (token.startsWith("0x") || token.startsWith("0X"))
                    token = new BigInteger(token.substring(2), 16).toString();
                char[] digits = token.toCharArray();
                for (int i = 0; i < digits.length; i++) digits[i] = (char) ('०' + digits[i] - '0');
                return new String(digits);
            }
            return Matcher.quoteReplacement(registers.getOrDefault(token.toLowerCase(Locale.ROOT), token));
        });
    }

    private void translate(BufferedReader input, java.io.BufferedWriter output) throws IOException, CompilationException {
        output.write("; Hi-Assembly x86-64 bhash " + NativePlatform.target() + "\n");
        String previous = "";
        int number = 0;
        for (String raw; (raw = input.readLine()) != null;) {
            number++;
            String line = withoutComment(raw);
            if (line.isEmpty()) continue;
            if (line.endsWith(":")) {
                output.write(line + "\n");
                previous = "";
            } else if (line.startsWith(".") || line.contains(" = ")) {
                // Preserve object metadata, unwind rules, alignment and literal data.
                output.write(";@ " + line + "\n");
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
                    output.write(operands(parts[1]));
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
