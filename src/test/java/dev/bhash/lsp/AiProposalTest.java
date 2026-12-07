// SPDX-License-Identifier: Apache-2.0
package dev.bhash.lsp;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.eclipse.lsp4j.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class AiProposalTest {
    @TempDir Path root;
    private BhashLanguageServer server;
    @BeforeEach void initialize() throws Exception {
        server=new BhashLanguageServer();var params=new InitializeParams();params.setWorkspaceFolders(List.of(new WorkspaceFolder(root.toUri().toString(),"test")));server.initialize(params).get(10,TimeUnit.SECONDS);
    }
    @AfterEach void close(){server.close();}
    @Test void validatesSyntaxAndTypesWithoutApplyingOrPublishing() throws Exception {
        Path source=root.resolve("main.bhash");String original="फलन मुख्य()->शून्य { लिखो(१); }";Files.writeString(source,original);
        var valid=validate(source,"फलन मुख्य()->शून्य { लिखो(२); }");assertTrue(valid.valid());assertTrue(valid.context().files().contains(source.toString()));
        var syntax=validate(source,"फलन मुख्य( {");assertFalse(syntax.valid());assertFalse(syntax.diagnostics().isEmpty());
        var types=validate(source,"फलन गलत()->पूर्णांक { लौटाओ सत्य; }");assertFalse(types.valid());
        assertEquals(original,Files.readString(source));
        // Proposal validation does not install its text in the server's open-buffer state.
        assertTrue(validate(source,original).valid());
    }
    @Test void usesUnsavedSiblingAndManifestOverlays() throws Exception {
        Files.createDirectories(root.resolve("src"));Path manifest=root.resolve("bhash.project"),source=root.resolve("src/main.bhash"),sibling=root.resolve("src/helper.bhash");
        Files.writeString(manifest,"name=ai\nsources=src\n");Files.writeString(source,"फलन मुख्य()->शून्य {}");Files.writeString(sibling,"फलन सहायक()->पूर्णांक { लौटाओ १; }");
        String candidate="फलन मुख्य()->शून्य { लिखो(सहायक()); }";assertTrue(validate(source,candidate).valid());
        server.didOpen(new DidOpenTextDocumentParams(new TextDocumentItem(sibling.toUri().toString(),"bhash",1,"फलन सहायक()->पूर्णांक { लौटाओ सत्य; }")));
        assertFalse(validate(source,candidate).valid());
        server.didClose(new DidCloseTextDocumentParams(new TextDocumentIdentifier(sibling.toUri().toString())));
        server.didOpen(new DidOpenTextDocumentParams(new TextDocumentItem(manifest.toUri().toString(),"bhash-project",1,"name=ai\nsources=other\n")));
        assertFalse(validate(source,candidate).valid());
        assertEquals("name=ai\nsources=src\n",Files.readString(manifest));
    }
    @Test void rejectsNonWorkspaceNonBhashAndOversizedProposals() throws Exception {
        assertThrows(ExecutionException.class,()->validate(root.resolveSibling("outside.bhash"),""));
        assertThrows(ExecutionException.class,()->validate(root.resolve("secret.txt"),""));
        assertThrows(ExecutionException.class,()->validate(root.resolve("main.bhash"),"क".repeat(90000)));
    }
    @Test void bundledReferenceExamplesUseRealBhashTypesAndControlFlow() throws Exception {
        Path source=root.resolve("reference.bhash");Files.writeString(source,"");
        assertTrue(validate(source,"""
            फलन नाम(अंक: पूर्णांक) -> पूर्णांक { लौटाओ अंक + १; }
            फलन मुख्य() -> शून्य {
                स्थिर अंक: पूर्णांक = १; मान अगला: पूर्णांक = नाम(अंक);
                स्थिर दशांश: दशमलव = १.५; स्थिर सही: तार्किक = सत्य;
                यदि (सही) { लिखो(दशांश); } अन्यथा { लिखो(अंक); }
                जबतक (अगला < ३) { अगला = अगला + १; }
            }
            """).valid());
    }
    private BhashLanguageServer.ProposalValidation validate(Path file,String text) throws Exception {
        return server.validateProposal(new BhashLanguageServer.ProposedSource(file.toUri().toString(),text)).get(20,TimeUnit.SECONDS);
    }
}
