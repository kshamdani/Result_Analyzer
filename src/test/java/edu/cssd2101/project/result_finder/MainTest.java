/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** End to end smoke test: the demonstration runs from a clean checkout and prints the workflow. */
class MainTest {

    private static String run(String... args) throws Exception {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            Main.main(args);
        } finally {
            System.setOut(original);
        }
        return captured.toString(StandardCharsets.UTF_8);
    }

    @Test
    void theBuiltInDemoShowsImportRejectionsAnExplainedReportAndAComparison() throws Exception {
        String out = run();
        assertTrue(out.contains("Import from built-in sample: 1 accepted, 5 rejected"));
        assertTrue(out.contains("Duplicate row"));
        assertTrue(out.contains("dropped by drop lowest rule"));
        assertTrue(out.contains("Policy comparison"));
        assertTrue(out.contains("missing-as-zero"));
    }

    @Test
    void theDemoIsRepeatable() throws Exception {
        assertEquals(run(), run());
    }

    @Test
    void theSampleCsvFileCanBeImported() throws Exception {
        // Maven runs tests from the project root, where data/sample-scores.csv lives.
        String out = run("data/sample-scores.csv");
        assertTrue(out.contains("Import from data/sample-scores.csv: 6 accepted, 3 rejected"));
    }

    @Test
    void aMissingCsvFileIsReportedAsAnIoErrorNotSwallowed() {
        org.junit.jupiter.api.Assertions.assertThrows(java.io.IOException.class, () -> run("data/does-not-exist.csv"));
    }
}
