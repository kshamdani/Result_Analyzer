/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.n;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** The comparison extension: several policies, one Gradebook, one immutable snapshot. */
class PolicyComparisonTest {

    private static Gradebook book() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("10"));
        book.markMissing("SYN-001", "E2");
        book.addLearner("SYN-002");
        return book;
    }

    private static PolicyComparison compare(Gradebook book) {
        return PolicyComparison.of(book, List.of(
                new WeightedPolicy("zero", MissingWorkRule.COUNT_AS_ZERO, RoundingRule.ONE_DECIMAL_HALF_UP),
                new WeightedPolicy("exclude", MissingWorkRule.EXCLUDE, RoundingRule.ONE_DECIMAL_HALF_UP)));
    }

    @Test
    void theSameLearnerGetsDifferentResultsUnderDifferentPolicies() {
        PolicyComparison c = compare(book());
        assertEquals(Optional.of(n("40.0")), c.finalPercent("SYN-001", "zero"));
        assertEquals(Optional.of(n("100.0")), c.finalPercent("SYN-001", "exclude"));
        assertEquals(Optional.empty(), c.finalPercent("SYN-002", "exclude")); // nothing recorded at all
        assertEquals(List.of("zero", "exclude"), c.policyNames());
        assertEquals(List.of("SYN-001", "SYN-002"), c.learnerIds());
    }

    @Test
    void theTableIsIdenticalWhenFormattedTwice() {
        PolicyComparison c = compare(book());
        ComparisonTableFormatter f = new ComparisonTableFormatter();
        assertEquals(f.format(c), f.format(c));
        assertTrue(f.format(c).contains("100.0%"));
        assertTrue(f.format(c).contains("none"));
    }

    @Test
    void invalidComparisonsAreRejected() {
        Gradebook book = book();
        WeightedPolicy p = Fixtures.policy(MissingWorkRule.EXCLUDE); // named "test"
        assertThrows(IllegalArgumentException.class, () -> PolicyComparison.of(book, List.of()));
        assertThrows(IllegalArgumentException.class, () -> PolicyComparison.of(book, List.of(p, p)));
        PolicyComparison c = compare(book);
        assertThrows(IllegalArgumentException.class, () -> c.finalPercent("SYN-001", "nope"));
        assertThrows(IllegalArgumentException.class, () -> c.finalPercent("SYN-404", "zero"));
    }

    @Test
    void reportsFromDifferentLearnerSetsCannotBeCompared() {
        Gradebook a = book();
        ResultReport first = a.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE));
        a.addLearner("SYN-003");
        ResultReport second = a.calculate(new WeightedPolicy("other", MissingWorkRule.EXCLUDE, RoundingRule.ONE_DECIMAL_HALF_UP));
        assertThrows(IllegalArgumentException.class, () -> new PolicyComparison(List.of(first, second)));
    }

    @Test
    void aComparisonIsASnapshotAndItsListIsUnmodifiable() {
        Gradebook book = book();
        PolicyComparison c = compare(book);
        String before = new ComparisonTableFormatter().format(c);
        book.recordScore("SYN-001", "E2", n("50"));
        assertEquals(before, new ComparisonTableFormatter().format(c));
        assertThrows(UnsupportedOperationException.class, () -> c.reports().clear());
    }
}
