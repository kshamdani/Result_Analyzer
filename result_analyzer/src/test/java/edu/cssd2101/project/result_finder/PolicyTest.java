/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.assessment;
import static edu.cssd2101.project.result_finder.Fixtures.finalOf;
import static edu.cssd2101.project.result_finder.Fixtures.n;
import static edu.cssd2101.project.result_finder.Fixtures.policy;
import static edu.cssd2101.project.result_finder.Fixtures.statusOf;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.RoundingMode;
import org.junit.jupiter.api.Test;

/** Calculation rules: missing versus zero, rescaling, boundaries and the single rounding step. */
class PolicyTest {

    // E1: 10/10 earns 40 of 100. E2 (weight 60, max 50) is the one we vary.

    @Test
    void zeroContributesZeroWhileMissingFollowsThePolicy() {
        Gradebook zero = Fixtures.twoAssessments();
        zero.recordScore("SYN-001", "E1", n("10"));
        zero.recordScore("SYN-001", "E2", n("0")); // handed in, earned nothing

        Gradebook missing = Fixtures.twoAssessments();
        missing.recordScore("SYN-001", "E1", n("10"));
        missing.markMissing("SYN-001", "E2");

        // A real zero is 40/100 under both policies...
        assertEquals("40.0", finalOf(zero.calculate(policy(MissingWorkRule.COUNT_AS_ZERO)), "SYN-001"));
        assertEquals("40.0", finalOf(zero.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
        // ...but a missing result is 40/100 or 100/100 depending on the policy.
        assertEquals("40.0", finalOf(missing.calculate(policy(MissingWorkRule.COUNT_AS_ZERO)), "SYN-001"));
        assertEquals("100.0", finalOf(missing.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }

    @Test
    void lineStatusesExplainWhatWasIncludedAndExcluded() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("0"));
        book.markMissing("SYN-001", "E2");
        ResultReport asZero = book.calculate(policy(MissingWorkRule.COUNT_AS_ZERO));
        ResultReport exclude = book.calculate(policy(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.COUNTED, statusOf(asZero, "SYN-001", "E1"));
        assertEquals(LineStatus.MISSING_SUBSTITUTED, statusOf(asZero, "SYN-001", "E2"));
        assertEquals(LineStatus.MISSING_EXCLUDED, statusOf(exclude, "SYN-001", "E2"));
        assertEquals("100", asZero.results().get(0).countedWeight().toPlainString());
        assertEquals("40", exclude.results().get(0).countedWeight().toPlainString());
    }

    @Test
    void minimumAndMaximumScoresGiveExactlyZeroAndHundred() {
        Gradebook book = Fixtures.twoAssessments();
        book.addLearner("SYN-002");
        for (String id : new String[] {"E1", "E2"}) {
            book.recordScore("SYN-001", id, n("0"));
            book.recordScore("SYN-002", id, book.assessments().get(id.equals("E1") ? 0 : 1).maxScore());
        }
        ResultReport report = book.calculate(policy(MissingWorkRule.EXCLUDE));
        assertEquals("0.0", finalOf(report, "SYN-001"));
        assertEquals("100.0", finalOf(report, "SYN-002"));
    }

    @Test
    void everythingMissingGivesNoResultUnderExcludeAndZeroUnderCountAsZero() {
        Gradebook book = Fixtures.twoAssessments(); // nothing recorded at all
        assertEquals("none", finalOf(book.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
        assertEquals("0.0", finalOf(book.calculate(policy(MissingWorkRule.COUNT_AS_ZERO)), "SYN-001"));
    }

    // ---------- rounding ----------

    private static Gradebook singleAssessmentWithPercent(String earned) {
        // one assessment, max 1000, so earned/10 is the exact percentage
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "1000", "100"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "A", n(earned));
        return book;
    }

    @Test
    void roundingBoundaryIsStable() {
        // 849.5 / 1000 = 84.95 exactly: HALF_UP gives 85.0, just below gives 84.9, just above 85.0
        assertEquals("85.0", finalOf(singleAssessmentWithPercent("849.5").calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
        assertEquals("84.9", finalOf(singleAssessmentWithPercent("849.49").calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
        assertEquals("85.0", finalOf(singleAssessmentWithPercent("849.51").calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
        // Running it again gives the same answer.
        Gradebook book = singleAssessmentWithPercent("849.5");
        assertEquals(finalOf(book.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"),
                finalOf(book.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }

    @Test
    void theRoundingModeIsThePolicysChoice() {
        Gradebook book = singleAssessmentWithPercent("849.5"); // exactly 84.95
        WeightedPolicy halfEven = new WeightedPolicy("even", MissingWorkRule.EXCLUDE, new RoundingRule(1, RoundingMode.HALF_EVEN));
        WeightedPolicy down = new WeightedPolicy("down", MissingWorkRule.EXCLUDE, new RoundingRule(1, RoundingMode.DOWN));
        assertEquals("85.0", finalOf(book.calculate(halfEven), "SYN-001")); // 84.95 -> even digit 0
        assertEquals("84.9", finalOf(book.calculate(down), "SYN-001"));
    }

    @Test
    void roundingHappensOnlyOnceAtTheEnd() {
        // Two assessments, each worth 50 with max 3. Each earns 1: exactly 1/3 of its share.
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("A", "x", "3", "50"));
        book.addAssessment(assessment("B", "x", "3", "50"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "A", n("1"));
        book.recordScore("SYN-001", "B", n("1"));
        // Rounding each share first (16.7 + 16.7) would give 33.4. Rounding once gives 33.3.
        assertEquals("33.3", finalOf(book.calculate(policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }

    // ---------- immutability ----------

    @Test
    void calculatingDoesNotChangeRecordedScores() {
        Gradebook book = Fixtures.twoAssessments();
        book.recordScore("SYN-001", "E1", n("6"));
        book.markMissing("SYN-001", "E2");
        book.calculate(policy(MissingWorkRule.COUNT_AS_ZERO));
        book.calculate(policy(MissingWorkRule.EXCLUDE));
        assertEquals(Score.recorded(n("6")), book.scoreOf("SYN-001", "E1"));
        assertEquals(Score.MISSING, book.scoreOf("SYN-001", "E2")); // still missing, not turned into 0
    }

    @Test
    void policiesDescribeTheirRules() {
        String text = new WeightedPolicy("p", MissingWorkRule.EXCLUDE, RoundingRule.ONE_DECIMAL_HALF_UP,
                java.util.List.of(new DropLowestRule("quiz", 1))).description();
        assertTrue(text.contains("excluded"));
        assertTrue(text.contains("drops the lowest 1 in category quiz"));
        assertTrue(text.contains("HALF_UP"));
    }
}