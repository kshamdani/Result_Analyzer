/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import java.util.Locale;

/** Presents a {@link PolicyComparison} as a fixed width text table (one row per learner). */
public final class ComparisonTableFormatter {

    /** Creates a formatter. It has no state, so one instance can be shared. */
    public ComparisonTableFormatter() {}

    /**
     * Formats a comparison. A pure function of its argument.
     *
     * @param comparison the comparison to present
     * @return the table text, ending with a newline
     */
    public String format(PolicyComparison comparison) {
        StringBuilder out = new StringBuilder();
        out.append(String.format(Locale.ROOT, "%-10s", "learner"));
        for (String name : comparison.policyNames()) {
            out.append(String.format(Locale.ROOT, " | %-36s", name));
        }
        out.append('\n');
        for (String learner : comparison.learnerIds()) {
            out.append(String.format(Locale.ROOT, "%-10s", learner));
            for (String name : comparison.policyNames()) {
                String shown =
                        comparison.finalPercent(learner, name).map(p -> p.toPlainString() + "%").orElse("none");
                out.append(String.format(Locale.ROOT, " | %-36s", shown));
            }
            out.append('\n');
        }
        return out.toString();
    }
}
