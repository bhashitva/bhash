// SPDX-License-Identifier: Apache-2.0
package dev.bhash.backend.wasm;

import dev.bhash.backend.ManagedEmitter;
import java.nio.file.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class BrowserPythonAssetsTest {
    @TempDir Path directory;
    @Test void workerProtocolIsIncludedOnlyForSemanticPythonUse() throws Exception {
        WasmCompiler.pythonAssets("// BhashPython.pythonCall is ordinary text",directory);
        assertEquals("{\"enabled\":false}\n",Files.readString(directory.resolve("python-config.json")));
        assertFalse(Files.exists(directory.resolve("python-worker.py")));
        assertTrue(Files.readString(directory.resolve("browser-python.js")).contains(WasmCompiler.PYODIDE_BASE));
        WasmCompiler.pythonAssets(ManagedEmitter.PYTHON_RUNTIME_HEADER,directory);
        assertEquals("{\"enabled\":true}\n",Files.readString(directory.resolve("python-config.json")));
        assertTrue(Files.readString(directory.resolve("python-worker.py")).contains("def dispatch("));
        assertTrue(WasmCompiler.manifest(directory).contains("python-worker.py"));
    }
}
