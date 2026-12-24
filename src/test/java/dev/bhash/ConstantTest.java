// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import dev.bhash.backend.CompilationException;
import dev.bhash.backend.ManagedEmitter;
import dev.bhash.backend.Target;
import dev.bhash.backend.jvm.JvmCompiler;
import dev.bhash.frontend.Frontend;
import dev.bhash.frontend.SourceFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ConstantTest {
    @TempDir Path directory;

    private List<SourceFile> files(String... sources) {
        var files = new ArrayList<SourceFile>();
        for (String source : sources) files.add(new SourceFile("file" + files.size() + ".bhash", source));
        return files;
    }

    private String run(List<SourceFile> sources, String name) throws Exception {
        Path jar = directory.resolve(name + ".jar");
        new JvmCompiler().compile(sources, jar);
        var process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-jar", jar.toString()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(0, process.waitFor(), output);
        return output.replace("\r\n", "\n");
    }

    private void reject(String... sources) {
        assertThrows(CompilationException.class, () -> ManagedEmitter.emit(files(sources), Target.JVM));
    }

    @Test void hexadecimalValuesAcrossIntegerContexts() throws Exception {
        var sources = files("""
            परिगणना रंग { लाल = +0XfF, नीला }
            फलन मुख्य() -> शून्य {
                लिखो(0xFFAD4567, -((0x8000000000000000)), 0X7fffFFFFFFFFffff);
                लिखो(परिवर्तित<पूर्णांक>(रंग.नीला));
                चयन (-0xA) { विकल्प -0Xa: लिखो("चयन"); }
                लिखो(मिलान(255){ विकल्प 0xff => "मिलान", शेष => "गलत" });
            }
            """);
        assertEquals("४२८९५४५५७५ -९२२३३७२०३६८५४७७५८०८ ९२२३३७२०३६८५४७७५८०७\n२५६\nचयन\nमिलान\n",
                run(sources, "hex"));
    }

    @Test void malformedAndOutOfRangeNumbersFail() {
        for (String value : List.of("0x", "0Xg", "0x१", "0x3G", "0x1_2", "0xAB.2"))
            assertFalse(Frontend.parse("bad", "स्थिर क: पूर्णांक = " + value + ";").valid(), value);
        for (String value : List.of("0x8000000000000000", "-0x8000000000000001", "0xFFFFFFFFFFFFFFFF"))
            reject("फलन मुख्य() -> शून्य { लिखो(" + value + "); }");
        reject("परिगणना रंग { लाल = 0x10, नीला = १६ } फलन मुख्य() -> शून्य {}");
        reject("फलन मुख्य() -> शून्य { चयन (१) { विकल्प 0x01: विकल्प १: लिखो(१); } }");
    }

    @Test void constantsResolveAcrossFilesInEitherOrder() throws Exception {
        var sources = files("""
            संकुल रंग;
            सार्वजनिक स्थिर सफ़ेद: पूर्णांक = सीमा | (सीमा << 8);
            निजी स्थिर आधारमान: पूर्णांक = 0xF0;
            स्थिर सीमा: पूर्णांक = आधारमान + 0xF;
            """, """
            संकुल रंग;
            निजी स्थिर आधारमान: पूर्णांक = 1;
            सार्वजनिक स्थिर अगला: पूर्णांक = सीमा + आधारमान;
            """, """
            संकुल ऐप;
            आयात रंग.सफ़ेद उपनाम मानकमान;
            स्थिर मिश्रण: पूर्णांक = मानकमान + रंग.अगला;
            फलन मुख्य() -> शून्य {
                लिखो(मानकमान, रंग.अगला, मिश्रण);
                चयन (रंग.अगला) { विकल्प रंग.अगला: लिखो("ठीक"); }
                { स्थिर मानकमान = 3; लिखो(मानकमान); }
            }
            """);
        String expected = "६५५३५ २५६ ६५७९१\nठीक\n३\n";
        assertEquals(expected, run(sources, "forward"));
        Collections.reverse(sources);
        assertEquals(expected, run(sources, "reversed"));
        assertNotNull(ManagedEmitter.emit(sources, Target.CLR));
    }

    @Test void scalarExpressionsAndLocalShadowing() throws Exception {
        var sources = files("""
            स्थिर संदेश: पाठ = "नमस्ते" + "!\\n";
            स्थिर दर: दशमलव = १.५ * २.०;
            स्थिर सही: तार्किक = दर == 3.0 || 1 / 0 == 1;
            स्थिर संख्या: पूर्णांक = -0X80;
            फलन पहचान(संख्या: पूर्णांक) -> पूर्णांक { लौटाओ संख्या; }
            फलन मुख्य() -> शून्य {
                लिखो(संदेश, दर, सही, संख्या, पहचान(2));
                स्थिर बदल = पहचान(1);
            }
            """);
        assertEquals("नमस्ते!\n ३.० सत्य -१२८ २\n", run(sources, "scalar"));
    }

    @Test void visibilityIsEnforcedForImportsAndQualifiedNames() {
        String library = "संकुल रंग; निजी स्थिर छिपा: पूर्णांक = 1; स्थिर सीमा: पूर्णांक = 2;";
        for (String name : List.of("छिपा", "सीमा")) {
            reject(library, "संकुल ऐप; आयात रंग." + name + "; फलन मुख्य() -> शून्य {}");
            reject(library, "संकुल ऐप; फलन मुख्य() -> शून्य { लिखो(रंग." + name + "); }");
        }
        reject(library, "संकुल रंग; फलन मुख्य() -> शून्य { लिखो(छिपा); }");
        reject(library, "संकुल रंग; आयात रंग.छिपा; फलन मुख्य() -> शून्य {}");
        reject(library, "संकुल रंग; स्थिर सीमा: पूर्णांक = 3; फलन मुख्य() -> शून्य {}");
    }

    @Test void invalidDeclarationsFailEvenWhenUnused() {
        String main = " फलन मुख्य() -> शून्य {}";
        for (String initializer : List.of("पढ़ो()", "सत्य", "1 / 0", "0x8000000000000000", "अज्ञात", "क"))
            reject("स्थिर क: पूर्णांक = " + initializer + ";" + main);
        reject("स्थिर क: पूर्णांक = ख;", "स्थिर ख: पूर्णांक = क;" + main);
        reject("स्थिर क: पूर्णांक = 1; फलन मुख्य() -> शून्य { क = 2; }");
        reject("संकुल रंग; सार्वजनिक स्थिर क: पूर्णांक = 1;", "फलन मुख्य() -> शून्य { रंग.क = 2; }");
        reject("स्थिर क: पूर्णांक = 1; स्थिर क: पूर्णांक = 2;" + main);
        reject("स्थिर क: पूर्णांक = 1; फलन क() -> शून्य {}" + main);
        reject("स्थिर क: पूर्णांक = 0xFF; फलन मुख्य() -> शून्य { चयन (1) { विकल्प क: विकल्प 255: लिखो(1); } }");
        reject("मान क: पूर्णांक = 1;" + main);
        reject("स्थिर क = 1;" + main);
        reject("सार्वजनिक निजी स्थिर क: पूर्णांक = 1;" + main);
    }
}
