/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 */

package edu.cssd2101.project.result_finder;

import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Command line demonstration. Run with no arguments for the built in synthetic scenario, or pass
 * the path of a CSV file (learner_id,assessment_id,score) to import into it afterwards.
 */
public final class Main {

    private Main() {}

    /**
     * Runs the demonstration.
     *
     * @param args optional: one CSV file path
     * @throws IOException if the CSV file cannot be read
     */
    public static void main(String[] args) throws IOException {
        Gradebook book = SyntheticData.generate(4, 2101L);

        // Make the zero vs missing difference visible on purpose.
        book.recordScore("SYN-001", "Q1", BigDecimal.ZERO);
        book.markMissing("SYN-002", "Q1");

        if (args.length == 1) {
            try (Reader reader = Files.newBufferedReader(Path.of(args[0]))) {
                printImport(CsvScoreImporter.importFrom(book, reader), args[0]);
            }
        } else {
            printImport(
                    CsvScoreImporter.importText(
                            book,
                            """
                            learner_id,assessment_id,score
                            SYN-003,Q2,9.5
                            SYN-003,Q2,1
                            SYN-004,FINAL,101
                            SYN-999,Q1,5
                            SYN-004,Q3,abc
                            SYN-004,A1
                            """),
                    "built-in sample");
        }

        RoundingRule rounding = RoundingRule.ONE_DECIMAL_HALF_UP;
        WeightedPolicy asZero = new WeightedPolicy("missing-as-zero", MissingWorkRule.COUNT_AS_ZERO, rounding);
        WeightedPolicy exclude = new WeightedPolicy("exclude-missing", MissingWorkRule.EXCLUDE, rounding);
        WeightedPolicy dropQuiz =
                new WeightedPolicy(
                        "exclude-missing + drop-lowest-quiz",
                        MissingWorkRule.EXCLUDE,
                        rounding,
                        List.of(new DropLowestRule("quiz", 1)));

        ReportFormatter formatter = new TextReportFormatter();
        System.out.println(formatter.format(book.calculate(dropQuiz)));

        System.out.println("Policy comparison (final percentage)");
        System.out.print(
                new ComparisonTableFormatter()
                        .format(PolicyComparison.of(book, List.of(asZero, exclude, dropQuiz))));
    }

    private static void printImport(ImportResult result, String source) {
        System.out.println("Import from " + source + ": " + result.accepted() + " accepted, "
                + result.rejected().size() + " rejected");
        for (RejectedRow row : result.rejected()) {
            System.out.println("  line " + row.lineNumber() + ": " + row.reason() + "  <" + row.content() + ">");
        }
        System.out.println();
    }
}
