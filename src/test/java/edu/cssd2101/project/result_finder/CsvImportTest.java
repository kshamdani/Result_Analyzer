package edu.cssd2101.project.result_finder;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

import static edu.cssd2101.project.result_finder.Fixtures.n;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Import contract: report every rejected row, keep every valid row, never corrupt state. */
class CsvImportTest {

    private static Gradebook book() {
        Gradebook book = Fixtures.twoAssessments();
        book.addLearner("SYN-002");
        return book;
    }

    @Test
    void validRowsAreAppliedIncludingMissingAndZero() {
        Gradebook book = book();
        ImportResult result = CsvScoreImporter.importText(book,
                "learner_id,assessment_id,score\nSYN-001,E1,0\nSYN-001,E2,\nSYN-002,E1,MISSING\nSYN-002,E2, 25.5 \n");
        assertTrue(result.isClean());
        assertEquals(4, result.accepted());
        assertEquals(Score.recorded(n("0")), book.scoreOf("SYN-001", "E1"));
        assertEquals(Score.MISSING, book.scoreOf("SYN-001", "E2"));
        assertEquals(Score.MISSING, book.scoreOf("SYN-002", "E1"));
        assertEquals(Score.recorded(n("25.5")), book.scoreOf("SYN-002", "E2"));
    }

    @Test
    void everyRejectedRowIsReportedWithLineNumberAndReason() {
        Gradebook book = book();
        ImportResult result = CsvScoreImporter.importText(book, String.join("\n",
                "SYN-001,E1,5",      // 1 ok
                "SYN-001,E1,6",      // 2 duplicate
                "SYN-001,E2,51",     // 3 above max
                "SYN-001,E2,-1",     // 4 negative
                "SYN-999,E1,1",      // 5 unknown learner
                "SYN-001,ZZ,1",      // 6 unknown assessment
                "SYN-001,E2,abc",    // 7 not a number
                "SYN-001,E2",        // 8 too few columns
                "SYN-001,E2,1,2",    // 9 too many columns
                "SYN-002,E2,50"));   // 10 ok
        assertEquals(2, result.accepted());
        assertEquals(8, result.rejected().size());
        assertEquals(2, result.rejected().get(0).lineNumber());
        assertTrue(result.rejected().get(0).reason().contains("Duplicate"));
        assertTrue(result.rejected().get(1).reason().contains("above the maximum"));
        assertTrue(result.rejected().get(2).reason().contains("negative"));
        assertTrue(result.rejected().get(3).reason().contains("Unknown learner"));
        assertTrue(result.rejected().get(4).reason().contains("Unknown assessment"));
        assertTrue(result.rejected().get(5).reason().contains("not a number"));
        assertTrue(result.rejected().get(6).reason().contains("3 columns"));
        assertEquals(9, result.rejected().get(7).lineNumber());
        assertFalse(result.isClean());
    }

    @Test
    void rejectedRowsDoNotCorruptValidRecords() {
        Gradebook book = book();
        book.recordScore("SYN-001", "E1", n("8")); // existing value
        CsvScoreImporter.importText(book, "SYN-001,E1,99\nSYN-001,E2,10\n"); // first is out of range
        assertEquals(Score.recorded(n("8")), book.scoreOf("SYN-001", "E1")); // untouched
        assertEquals(Score.recorded(n("10")), book.scoreOf("SYN-001", "E2")); // later valid row kept
    }

    @Test
    void aRejectedDuplicateDoesNotOverwriteTheFirstValue() {
        Gradebook book = book();
        CsvScoreImporter.importText(book, "SYN-001,E1,3\nSYN-001,E1,9\n");
        assertEquals(Score.recorded(n("3")), book.scoreOf("SYN-001", "E1"));
    }

    @Test
    void aRowRejectedForRangeDoesNotMakeALaterCorrectionALikeDuplicate() {
        Gradebook book = book();
        ImportResult result = CsvScoreImporter.importText(book, "SYN-001,E1,99\nSYN-001,E1,9\n");
        assertEquals(1, result.accepted());
        assertEquals(Score.recorded(n("9")), book.scoreOf("SYN-001", "E1"));
    }

    @Test
    void blankLinesAreSkippedAndLineNumbersStayTrue() {
        ImportResult result = CsvScoreImporter.importText(book(), "\n\nSYN-001,E1,xx\n");
        assertEquals(3, result.rejected().get(0).lineNumber());
    }

    @Test
    void emptyInputIsCleanAndAcceptsNothing() {
        ImportResult result = CsvScoreImporter.importText(book(), "");
        assertTrue(result.isClean());
        assertEquals(0, result.accepted());
    }
}
