/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.n;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Reports are immutable, ordered deterministically and formatted without side effects. */
class ReportTest {

    private static Gradebook sample() {
        Gradebook book = Fixtures.twoAssessments();
        book.addLearner("SYN-000"); // added last, must still be listed first
        book.recordScore("SYN-001", "E1", n("0"));
        book.markMissing("SYN-001", "E2");
        return book;
    }

    @Test
    void formattingTheSameReportTwiceGivesIdenticalText() {
        ResultReport report = sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        ReportFormatter formatter = new TextReportFormatter();
        assertEquals(formatter.format(report), formatter.format(report));
    }

    @Test
    void equalInputsGiveEqualReportsAndEqualText() {
        ReportFormatter formatter = new TextReportFormatter();
        ResultReport a = sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        ResultReport b = sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        assertEquals(a, b);
        assertEquals(formatter.format(a), formatter.format(b));
    }

    @Test
    void learnersAreSortedAndAssessmentsFollowConfigurationOrder() {
        String text = new TextReportFormatter().format(sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)));
        assertTrue(text.indexOf("Learner SYN-000") < text.indexOf("Learner SYN-001"));
        assertTrue(text.indexOf("E1 ") < text.indexOf("E2 "));
    }

    @Test
    void theTextExplainsIncludedAndExcludedValues() {
        String text = new TextReportFormatter().format(sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)));
        assertTrue(text.contains("MISSING"));
        assertTrue(text.contains("missing, excluded from the calculation"));
        assertTrue(text.contains("counted"));
        assertTrue(text.contains("Counted weight: 40 of 100"));
        assertTrue(text.contains("Final result: 0.0%"));
        assertTrue(text.contains("Final result: none (no weight was counted)")); // SYN-000 has nothing
    }

    @Test
    void aReportIsASnapshotThatLaterChangesCannotAlter() {
        Gradebook book = sample();
        ResultReport before = book.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        String textBefore = new TextReportFormatter().format(before);
        book.recordScore("SYN-001", "E2", n("50"));
        assertEquals(textBefore, new TextReportFormatter().format(before));
    }

    @Test
    void reportCollectionsCannotBeModified() {
        ResultReport report = sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        assertThrows(UnsupportedOperationException.class, () -> report.results().clear());
        assertThrows(UnsupportedOperationException.class, () -> report.results().get(0).lines().clear());
    }

    @Test
    void aReportBuiltFromAMutableListIsNotAffectedByThatList() {
        List<LearnerResult> source = new ArrayList<>(sample().calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)).results());
        ResultReport report = new ResultReport("p", "d", n("100"), source);
        source.clear();
        assertEquals(2, report.results().size());
    }
}
