// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend.llvm;

import dev.bhash.backend.CompilationException;
import dev.bhash.cli.Main;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HindiAssemblyTest {
    @TempDir Path directory;

    @Test void translatesInstructionsButPreservesSymbolsAndLongLiteralData() throws Exception {
        Path assembly = directory.resolve("program.s");
        Path listing = directory.resolve("program.hasm");
        String data = ".asciz \"" + "x#y\\\"".repeat(5000) + "\"";
        Files.writeString(assembly, """
                .intel_syntax noprefix
                .text
                bfn0:
                    mov rax, qword ptr [rsp + 104] # reload
                    imul rax, r8
                    cmp rax, 0x10
                    je .LBB2_3
                    dec rcx
                    jne .LBB2_1
                    call bh_trace_enter
                    ret
                """ + data + " # literal\n");
        HindiAssembly.write(assembly, listing);
        String text = Files.readString(listing);
        assertTrue(text.contains("रखो आर-ए-एक्स, ६४ [आर-एस-पी + १०४]"));
        assertTrue(text.contains("सच्चिह्न-गुणा आर-ए-एक्स, आर-८"));
        assertTrue(text.contains("तुलना आर-ए-एक्स, १६"));
        assertTrue(text.contains("बराबर-पर-कूदो .LBB2_3"));
        assertTrue(text.contains("अशून्य-पर-कूदो .LBB2_1"));
        assertTrue(text.contains("बुलाओ bh_trace_enter"));
        assertTrue(text.endsWith(";@ " + data + "\n"));
        Files.writeString(assembly, "unknown_opcode rax\n");
        assertThrows(CompilationException.class, () -> HindiAssembly.write(assembly, listing));
        assertEquals(text, Files.readString(listing));
    }

    private int invoke(String... args) {
        var output = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
        return Main.run(args, output, output);
    }

    @Test void rejectsIncompatibleAndDuplicateOptions() throws Exception {
        Path source = directory.resolve("example.bhash");
        Files.writeString(source, "फलन मुख्य() -> शून्य { लिखो(१); }");
        assertEquals(2, invoke("compile", source.toString(), "--emit-hasm", "--target", "jvm"));
        assertEquals(2, invoke("run", source.toString(), "--target", "native", "--emit-hasm"));
        assertEquals(2, invoke("compile", source.toString(), "--target", "native", "--emit-hasm", "--emit-hasm"));
        assertFalse(Files.exists(directory.resolve("example.hasm")));
    }

    @Test void nativeCompileEmitsListingAndExecutableOnlyWhenRequested() throws Exception {
        assumeTrue(NativePlatform.supported() && !NativePlatform.macos());
        try {
            NativeToolchain.require(directory);
        } catch (IOException | CompilationException e) {
            if (Boolean.parseBoolean(System.getenv("BHASH_REQUIRE_NATIVE"))) throw e;
            assumeTrue(false, e.getMessage());
        }
        Path source = directory.resolve("factorial.bhash");
        Files.writeString(source, """
                फलन क्रमगुणित(न: पूर्णांक) -> पूर्णांक {
                    मान फल: पूर्णांक = १;
                    मान क: पूर्णांक = २;
                    जबतक (क <= न) { फल = फल * क; क = क + १; }
                    लौटाओ फल;
                }
                फलन मुख्य() -> शून्य { लिखो(क्रमगुणित(५)); }
                """);
        Path program = directory.resolve("factorial" + NativePlatform.executableSuffix());
        assertEquals(0, invoke("compile", source.toString(), "--emit-hasm", "--target", "native",
                "--debug", "-o", program.toString()));
        String listing = Files.readString(directory.resolve("factorial.hasm"));
        assertTrue(listing.contains("सच्चिह्न-गुणा"));
        assertTrue(listing.contains("बुलाओ bh_print_int"));
        var process = new ProcessBuilder(program.toString()).start();
        assertTrue(process.waitFor(30, TimeUnit.SECONDS));
        assertEquals(0, process.exitValue());
        assertEquals("१२०", new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip());
        Path plain = directory.resolve("plain" + NativePlatform.executableSuffix());
        assertEquals(0, invoke("compile", source.toString(), "--target", "native", "-o", plain.toString()));
        assertTrue(Files.isRegularFile(plain));
        assertFalse(Files.exists(directory.resolve("plain.hasm")));
    }
}
