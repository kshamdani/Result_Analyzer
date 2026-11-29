/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Plain-text explanation of a report. Learners appear in id order and assessments in configuration
 * order (both fixed by the Gradebook's sorted and insertion ordered maps), so the output is stable.
 * Uses Locale.ROOT and "\n".
 */
public final class TextReportFormatter implements ReportFormatter {

    /** Creates a formatter. It has no state, so one instance can be shared. */
    public TextReportFormatter() {}

    @Override
    public String format(ResultReport report) {
        StringBuilder out = new StringBuilder();
        out.append("Policy: ").append(report.policyName()).append('\n');
        out.append("  ").append(report.policyDescription()).append('\n');
        out.append("  Required total weight: ").append(plain(report.requiredTotalWeight())).append('\n');
        for (LearnerResult result : report.results()) {
            out.append('\n').append("Learner ").append(result.learnerId()).append('\n');
            for (LineItem line : result.lines()) {
                Assessment a = line.assessment();
                String score =
                        switch (line.score()) {
                            case Score.Recorded r -> plain(r.value());
                            case Score.Missing m -> "MISSING";
                        };
                out.append(
                        String.format(
                                Locale.ROOT,
                                "  %-8s %-12s %7s / %-6s weight %-6s %s\n",
                                a.id(),
                                a.category(),
                                score,
                                plain(a.maxScore()),
                                plain(a.weight()),
                                line.status().explanation()));
            }
            out.append("  Counted weight: ")
                    .append(plain(result.countedWeight()))
                    .append(" of ")
                    .append(plain(report.requiredTotalWeight()))
                    .append('\n');
            out.append("  Final result: ")
                    .append(
                            result.finalPercent()
                                    .map(p -> p.toPlainString() + "%")
                                    .orElse("none (no weight was counted)"))
                    .append('\n');
        }
        return out.toString();
    }

    // 100 prints as "100", not "1E+2"; 2.50 prints as "2.5".
    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
