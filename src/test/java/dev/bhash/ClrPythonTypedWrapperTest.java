// SPDX-License-Identifier: Apache-2.0
package dev.bhash;

import org.junit.jupiter.api.condition.EnabledIf;

@EnabledIf("dotnetAvailable")
class ClrPythonTypedWrapperTest extends PythonTypedWrapperTest {
    @Override boolean clr() { return true; }
    static boolean dotnetAvailable() { return ClrCompilerTest.dotnetAvailable(); }
}
