// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import dev.bhash.backend.llvm.NativeToolchain;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.condition.EnabledIf;

@EnabledIf("nativeAvailable")
class NativePythonTypedWrapperTest extends PythonTypedWrapperTest {
    @Override boolean nativeTarget() { return true; }

    static boolean nativeAvailable() {
        if (Boolean.parseBoolean(System.getenv("BHASH_REQUIRE_NATIVE"))) return true;
        try {
            NativeToolchain.doctor();
            return true;
        } catch (Exception unavailable) {
            return false;
        }
    }

    @BeforeAll static void requireNativeToolchain() throws Exception {
        NativeToolchain.doctor();
    }
}
