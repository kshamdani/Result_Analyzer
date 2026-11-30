/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.n;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Behaviour under failure: broken input sources, hand built bad data and null arguments. */
class RobustnessTest {

    /** A reader that serves some text and then fails, like a file on a disconnected drive. */
    private static final class FailingReader extends Reader {
        private final StringReader first;
        private boolean closed;

        FailingReader(String text) {
            first = new StringReader(text);
        }

        @Override
        public int read(char[] buffer, int offset, int length) throws IOException {
            int count = first.read(buffer, offset, length);
            if (count == -1) {
                throw new IOException("disk went away");
            }
            return count;
        }

        @Override
        public void close() {
            closed = true;
            first.close();
        }
    }

    @Test
    void aReaderThatFailsMidImportKeepsTheRowsAlreadyAppliedAndConsistent() {
        Gradebook book = Fixtures.twoAssessments();
        FailingReader reader = new FailingReader("SYN-001,E1,4\nSYN-001,E2,20\n");
        IOException error = assertThrows(IOException.class, () -> CsvScoreImporter.importFrom(book, reader));
        assertEquals("disk went away", error.getMessage());
        // Whatever was applied is a complete, valid row; nothing is half written.
        assertEquals(Score.recorded(n("4")), book.scoreOf("SYN-001", "E1"));
        assertEquals(Score.recorded(n("20")), book.scoreOf("SYN-001", "E2"));
        assertTrue(book.isConfigurationComplete());
        book.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)); // still usable afterwards
    }

    @Test
    void aByteOrderMarkBeforeTheHeaderIsIgnored() {
        Gradebook book = Fixtures.twoAssessments();
        ImportResult result = CsvScoreImporter.importText(book, "\uFEFFlearner_id,assessment_id,score\nSYN-001,E1,5\n");
        assertTrue(result.isClean());
        assertEquals(1, result.accepted());
    }

    @Test
    void windowsLineEndingsAreAccepted() {
        ImportResult result = CsvScoreImporter.importText(Fixtures.twoAssessments(), "SYN-001,E1,5\r\nSYN-001,E2,7\r\n");
        assertEquals(2, result.accepted());
    }

    @Test
    void nullArgumentsAreRejectedClearly() {
        Gradebook book = Fixtures.twoAssessments();
        assertThrows(IllegalArgumentException.class, () -> CsvScoreImporter.importText(book, null));
        assertThrows(IllegalArgumentException.class, () -> CsvScoreImporter.importFrom(null, new StringReader("")));
        assertThrows(IllegalArgumentException.class, () -> CsvScoreImporter.importFrom(book, null));
        assertThrows(IllegalArgumentException.class, () -> book.calculate(null));
    }

    @Test
    void aHandBuiltRecordWithAScoreAboveTheMaximumIsRejectedByThePolicy() {
        // The Gradebook can never produce this record, but the policy does not rely on that.
        LearnerRecord forged = new LearnerRecord("SYN-001", Map.of("E1", Score.recorded(n("11"))));
        List<Assessment> assessments = Fixtures.twoAssessments().assessments();
        assertThrows(IllegalArgumentException.class, () -> Fixtures.policy(MissingWorkRule.EXCLUDE).calculate(forged, assessments));
    }

    @Test
    void duplicateAssessmentIdsPassedStraightToAPolicyAreRejected() {
        Assessment a = Fixtures.assessment("E1", "exam", "10", "50");
        LearnerRecord record = new LearnerRecord("SYN-001", Map.of());
        assertThrows(IllegalArgumentException.class, () -> Fixtures.policy(MissingWorkRule.EXCLUDE).calculate(record, List.of(a, a)));
    }

    @Test
    void policyConstructorsRejectMissingParts() {
        RoundingRule r = RoundingRule.ONE_DECIMAL_HALF_UP;
        assertThrows(IllegalArgumentException.class, () -> new WeightedPolicy(" ", MissingWorkRule.EXCLUDE, r));
        assertThrows(IllegalArgumentException.class, () -> new WeightedPolicy(null, MissingWorkRule.EXCLUDE, r));
        assertThrows(IllegalArgumentException.class, () -> new WeightedPolicy("p", null, r));
        assertThrows(IllegalArgumentException.class, () -> new WeightedPolicy("p", MissingWorkRule.EXCLUDE, null));
    }

    @Test
    void aPolicyThatThrowsLeavesTheGradebookUsable() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("5"));
        CalculationPolicy broken = new CalculationPolicy() {
            public String name() { return "broken"; }
            public String description() { return "always fails"; }
            public LearnerResult calculate(LearnerRecord record, List<Assessment> assessments) {
                throw new IllegalStateException("boom");
            }
        };
        assertThrows(IllegalStateException.class, () -> book.calculate(broken));
        assertEquals(Score.recorded(n("5")), book.scoreOf("SYN-001", "E1"));
        assertEquals("50.0", Fixtures.finalOf(book.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }
}
