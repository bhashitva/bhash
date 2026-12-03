// SPDX-License-Identifier: Apache-2.0
package dev.bhash.python;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Hindi-first binding catalog for the initial numerical libraries. */
public final class StatisticsBindings {
    private record Entry(PythonSession.Binding binding, String english) {}

    private static final Map<String, Entry> FUNCTIONS = Map.of(
        "माध्य", entry("statistics", "mean", "mean"),
        "माध्यिका", entry("statistics", "median", "median"),
        "मानकविचलन", entry("statistics", "stdev", "stdev"),
        "अंकगणितीयमाध्य", entry("numpy", "mean", "numpy.mean"),
        "प्रसरण", entry("numpy", "var", "numpy.var")
    );

    private StatisticsBindings() {}

    private static Entry entry(String module, String function, String english) {
        return new Entry(new PythonSession.Binding(module, function,
            List.of(PythonSession.Argument.NUMBER_LIST), PythonSession.Result.NUMBER), english);
    }

    public static double calculate(PythonSession session, String name, List<? extends Number> data,
                                   boolean englishAliases) throws IOException, InterruptedException {
        var entry = FUNCTIONS.get(name);
        if (entry == null && englishAliases) {
            entry = FUNCTIONS.values().stream().filter(item -> item.english().equals(name)).findFirst().orElse(null);
        }
        if (entry == null) throw new IllegalArgumentException("Unknown statistics binding: " + name);
        return (double) session.call(entry.binding(), data);
    }
}
