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

    @Test void translatesInstructionsLabelsDirectivesAndComments() throws Exception {
        Path assembly = directory.resolve("program.s");
        Path listing = directory.resolve("program.hasm");
        Files.writeString(assembly, """
                .intel_syntax noprefix
                .text
                .globl bfn0
                .p2align 4, 0x90 # -- Begin function bfn0
                bfn0: # @bfn0
                    mov rax, qword ptr [rsp + 104] # reload
                    imul rax, r8
                    cmp rax, 0x10
                    je .LBB2_3
                .LBB2_1: # %bb.1: # %loop
                # in Loop: Header=BB2_1 Depth=1
                    dec rcx
                    jne .LBB2_1
                .LBB2_3:
                    call bh_trace_enter
                    lea rdx, [rip + ".Lclass-5"]
                    ret
                # -- End function
                .long .Lfunc_end2-.Lfunc_begin2 # DW_AT_high_pc
                .section .rodata,"a",@progbits
                .cfi_def_cfa_offset 16
                .seh_stackalloc 48
                .loc 1 8 5 is_stmt 0
                .globl unknown_9
                unknown_9:
                """);
        HindiAssembly.write(assembly, listing);
        String text = Files.readString(listing);
        assertTrue(text.contains("रखो आर-ए-एक्स, ६४ [आर-एस-पी + १०४]"));
        assertTrue(text.contains("सच्चिह्न-गुणा आर-ए-एक्स, आर-८"));
        assertTrue(text.contains("तुलना आर-ए-एक्स, १६"));
        assertTrue(text.startsWith("; हिंदी-असेंबली एक्स८६-६४ भाष "));
        assertTrue(text.contains(";@ .इंटेल_वाक्यविन्यास बिना_उपसर्ग\n;@ .कोड"));
        assertTrue(text.contains(";@ .सार्वजनिक फलन०"));
        assertTrue(text.contains("; फलन आरंभ फलन०\n;@ .घात_संरेखण ४, १४४\nफलन०:"));
        assertTrue(text.contains("; फिर से पढ़ा"));
        assertTrue(text.contains("बराबर-पर-कूदो .खंड२_३"));
        assertTrue(text.contains(".खंड२_१:"));
        assertTrue(text.contains("; खंड.१: दोहराव"));
        assertTrue(text.contains("; में दोहराव: आरंभ=.खंड२_१ गहराई=१"));
        assertTrue(text.contains("; ड्वार्फ़_गुण_ऊपरी_निर्देश_पता"));
        assertTrue(text.contains("अशून्य-पर-कूदो .खंड२_१"));
        assertTrue(text.contains("बुलाओ अनुसरण_प्रवेश"));
        assertTrue(text.contains("\".वर्ग-५\""));
        assertTrue(text.contains("; फलन अंत"));
        assertTrue(text.contains(";@ .दीर्घ .फलन_अंत२-.फलन_आरंभ२"));
        assertTrue(text.contains(";@ .खंड .पठनीय_डेटा,\"\\{९७}\",@डेटा"));
        assertTrue(text.contains(";@ .ढाँचा_विस्थापन १६"));
        assertTrue(text.contains(";@ .ढेर_आवंटन ४८"));
        assertTrue(text.contains(";@ .स्थान १ ८ ५ कथन ०"));
        assertTrue(text.contains(";@ .सार्वजनिक चिह्न{११७.११०.१०७.११०.१११.११९.११०.९५.५७}\n"
                + "चिह्न{११७.११०.१०७.११०.१११.११९.११०.९५.५७}:"));
        assertFalse(text.matches("(?s).*[a-zA-Z0-9].*"));
        Files.writeString(assembly, "unknown_opcode rax\n");
        assertThrows(CompilationException.class, () -> HindiAssembly.write(assembly, listing));
        assertEquals(text, Files.readString(listing));
    }

    @Test void preservesEscapesAndHashesInLongLiteralRecords() throws Exception {
        Path assembly = directory.resolve("program.s");
        Path listing = directory.resolve("program.hasm");
        String data = "x#y\\\"".repeat(5000);
        Files.writeString(assembly, ".asciz \"" + data + "\" # end\n");
        HindiAssembly.write(assembly, listing);
        assertTrue(Files.readString(listing).endsWith("; अंत\n;@ .शून्यांत_अक्षर \""
                + "\\{१२०}#\\{१२१}\\\"".repeat(5000) + "\"\n"));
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
        assertTrue(listing.contains("बुलाओ पूर्णांक_छापो"));
        assertTrue(listing.contains("फलन०:"));
        assertTrue(listing.contains(";@ .स्थान"));
        assertFalse(listing.matches("(?s).*[a-zA-Z0-9].*"));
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
