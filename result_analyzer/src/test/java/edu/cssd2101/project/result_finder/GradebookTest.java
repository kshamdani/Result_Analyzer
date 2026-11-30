/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.assessment;
import static edu.cssd2101.project.result_finder.Fixtures.n;
import static edu.cssd2101.project.result_finder.Fixtures.policy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Invariants the Gradebook protects: weights, ranges, missing vs zero, atomic rejection. */
class GradebookTest {

    // ---------- weights ----------

    @Test
    void weightsAboveTheRequiredTotalAreRejectedAndNothingIsAdded() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "10", "60"));
        assertThrows(IllegalArgumentException.class, () -> book.addAssessment(assessment("B", "x", "10", "40.01")));
        assertEquals(1, book.assessments().size());
        assertEquals("60", book.totalWeight().toPlainString());
    }

    @Test
    void weightsExactlyAtTheTotalAreAccepted() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "10", "60"));
        book.addAssessment(assessment("B", "x", "10", "40"));
        assertTrue(book.isConfigurationComplete());
    }

    @Test
    void weightsBelowTheTotalBlockCalculation() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "10", "60"));
        book.addLearner("SYN-001");
        assertFalse(book.isConfigurationComplete());
        assertThrows(IllegalStateException.class, () -> book.calculate(policy(MissingWorkRule.EXCLUDE)));
    }

    @Test
    void anEmptyConfigurationCannotBeCalculated() {
        assertThrows(IllegalStateException.class, () -> new Gradebook(n("100")).calculate(policy(MissingWorkRule.EXCLUDE)));
    }

    @Test
    void aNonStandardRequiredTotalIsHonoured() {
        Gradebook book = new Gradebook(n("50"));
        book.addAssessment(assessment("A", "x", "10", "50"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "A", n("10"));
        assertEquals("100.0", Fixtures.finalOf(book.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }

    @Test
    void duplicateAndInvalidConfigurationIsRejected() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "10", "10"));
        assertThrows(IllegalArgumentException.class, () -> book.addAssessment(assessment("A", "x", "10", "10")));
        assertThrows(IllegalArgumentException.class, () -> book.addAssessment(null));
        assertThrows(IllegalArgumentException.class, () -> new Gradebook(n("0")));
        assertThrows(IllegalArgumentException.class, () -> new Gradebook(null));
        book.addLearner("SYN-001");
        assertThrows(IllegalArgumentException.class, () -> book.addLearner("SYN-001"));
        assertThrows(IllegalArgumentException.class, () -> book.addLearner("has space"));
    }

    @Test
    void returnedAssessmentListCannotChangeTheGradebook() {
        Gradebook book = Fixtures.twoAssessments();
        assertThrows(UnsupportedOperationException.class, () -> book.assessments().clear());
        assertThrows(UnsupportedOperationException.class, () -> book.learnerIds().clear());
        assertEquals(2, book.assessments().size());
    }

    // ---------- score ranges ----------

    @Test
    void scoresExactlyAtMinimumAndMaximumAreAccepted() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("0"));
        assertEquals(Score.recorded(n("0")), book.scoreOf("SYN-001", "E1"));
        book.recordScore("SYN-001", "E1", n("10"));
        assertEquals(Score.recorded(n("10")), book.scoreOf("SYN-001", "E1"));
    }

    @Test
    void scoresJustOutsideTheRangeAreRejectedAndThePreviousValueSurvives() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("7"));
        assertThrows(IllegalArgumentException.class, () -> book.recordScore("SYN-001", "E1", n("10.01")));
        assertThrows(IllegalArgumentException.class, () -> book.recordScore("SYN-001", "E1", n("-0.01")));
        assertThrows(IllegalArgumentException.class, () -> book.recordScore("SYN-001", "E1", null));
        assertEquals(Score.recorded(n("7")), book.scoreOf("SYN-001", "E1"));
    }

    @Test
    void unknownIdsAreRejected() {
        Gradebook book = Fixtures.twoAssessments();
        assertThrows(IllegalArgumentException.class, () -> book.recordScore("NOPE", "E1", n("1")));
        assertThrows(IllegalArgumentException.class, () -> book.recordScore("SYN-001", "NOPE", n("1")));
        assertThrows(IllegalArgumentException.class, () -> book.markMissing("NOPE", "E1"));
        assertThrows(IllegalArgumentException.class, () -> book.scoreOf("SYN-001", "NOPE"));
    }

    // ---------- record, replace, missing ----------

    @Test
    void recordReplaceAndMarkMissingOverwriteEachOther() {
        Gradebook book = Fixtures.twoAssessments();
        assertEquals(Score.MISSING, book.scoreOf("SYN-001", "E1")); // never recorded
        book.recordScore("SYN-001", "E1", n("3"));
        book.recordScore("SYN-001", "E1", n("4")); // replace
        assertEquals(Score.recorded(n("4")), book.scoreOf("SYN-001", "E1"));
        book.markMissing("SYN-001", "E1");
        assertEquals(Score.MISSING, book.scoreOf("SYN-001", "E1"));
        book.recordScore("SYN-001", "E1", n("0")); // zero is not missing
        assertEquals(Score.recorded(n("0")), book.scoreOf("SYN-001", "E1"));
    }

    @Test
    void learnersAreListedInSortedOrderWhateverTheInsertionOrder() {
        Gradebook book = Fixtures.twoAssessments();
        book.addLearner("SYN-003");
        book.addLearner("SYN-002");
        assertEquals(java.util.List.of("SYN-001", "SYN-002", "SYN-003"), book.learnerIds());
    }
}
