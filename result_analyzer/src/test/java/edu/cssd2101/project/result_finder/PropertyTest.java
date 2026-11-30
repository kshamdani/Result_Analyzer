/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Invariants that must hold for every synthetic Gradebook, checked across 200 seeds. */
class PropertyTest {

    private static final int SEEDS = 200;

    private static List<WeightedPolicy> policies() {
        RoundingRule r = RoundingRule.ONE_DECIMAL_HALF_UP;
        return List.of(
                new WeightedPolicy("zero", MissingWorkRule.COUNT_AS_ZERO, r),
                new WeightedPolicy("exclude", MissingWorkRule.EXCLUDE, r),
                new WeightedPolicy("zero+drop", MissingWorkRule.COUNT_AS_ZERO, r, List.of(new DropLowestRule("quiz", 1), new DropLowestRule("assignment", 1))),
                new WeightedPolicy("exclude+drop2", MissingWorkRule.EXCLUDE, r, List.of(new DropLowestRule("quiz", 2))));
    }

    @Test
    void finalPercentagesAreAlwaysBetweenZeroAndOneHundred() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Gradebook book = SyntheticData.generate(10, seed);
            for (WeightedPolicy p : policies()) {
                for (LearnerResult r : book.calculate(p).results()) {
                    r.finalPercent().ifPresent(v -> {
                        assertTrue(v.signum() >= 0, "negative result " + v);
                        assertTrue(v.compareTo(BigDecimal.valueOf(100)) <= 0, "above 100: " + v);
                    });
                }
            }
        }
    }

    @Test
    void calculatingNeverChangesAnyRecordedScore() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Gradebook book = SyntheticData.generate(5, seed);
            List<Score> before = allScores(book);
            for (WeightedPolicy p : policies()) {
                book.calculate(p);
            }
            assertEquals(before, allScores(book));
        }
    }

    @Test
    void withNoMissingWorkAndNoDropsBothMissingRulesAgree() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Gradebook book = SyntheticData.generate(5, seed);
            for (String learner : book.learnerIds()) {
                for (Assessment a : book.assessments()) {
                    if (book.scoreOf(learner, a.id()) == Score.MISSING) {
                        book.recordScore(learner, a.id(), a.maxScore().divide(BigDecimal.TWO));
                    }
                }
            }
            ResultReport zero = book.calculate(policies().get(0));
            ResultReport exclude = book.calculate(policies().get(1));
            for (int i = 0; i < zero.results().size(); i++) {
                assertEquals(zero.results().get(i).finalPercent(), exclude.results().get(i).finalPercent());
            }
        }
    }

    @Test
    void countingMissingAsZeroAlwaysKeepsTheFullWeightWhileExcludingNeverCountsMore() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Gradebook book = SyntheticData.generate(8, seed);
            ResultReport zero = book.calculate(policies().get(0));
            ResultReport exclude = book.calculate(policies().get(1));
            for (int i = 0; i < zero.results().size(); i++) {
                BigDecimal zeroWeight = zero.results().get(i).countedWeight();
                assertEquals(0, zeroWeight.compareTo(BigDecimal.valueOf(100)));
                assertTrue(zeroWeight.compareTo(exclude.results().get(i).countedWeight()) >= 0);
            }
        }
    }

    @Test
    void droppingNeverRemovesMoreThanTheRuleAllowsAndAlwaysLeavesOnePerCategory() {
        for (long seed = 0; seed < SEEDS; seed++) {
            Gradebook book = SyntheticData.generate(10, seed);
            for (LearnerResult r : book.calculate(policies().get(3)).results()) {
                long dropped = r.lines().stream()
                        .filter(l -> l.status() == LineStatus.DROPPED_LOWEST).count();
                long quizzesLeft = r.lines().stream()
                        .filter(l -> l.assessment().category().equals("quiz") && l.status().isIncluded()).count();
                assertTrue(dropped <= 2);
                assertTrue(r.lines().stream().filter(l -> l.status() == LineStatus.DROPPED_LOWEST)
                        .allMatch(l -> l.assessment().category().equals("quiz")));
                long quizCandidates = r.lines().stream()
                        .filter(l -> l.assessment().category().equals("quiz") && l.status() != LineStatus.MISSING_EXCLUDED).count();
                // rule "drop 2": drops exactly 2 when there are more than 2 candidates, otherwise none
                assertEquals(quizCandidates > 2 ? 2 : 0, dropped);
                assertTrue(quizCandidates == 0 || quizzesLeft >= 1);
            }
        }
    }

    @Test
    void theReportListsEveryConfiguredAssessmentOncePerLearner() {
        Gradebook book = SyntheticData.generate(6, 99L);
        for (LearnerResult r : book.calculate(policies().get(2)).results()) {
            assertEquals(book.assessments().size(), r.lines().size());
            for (int i = 0; i < r.lines().size(); i++) {
                assertEquals(book.assessments().get(i), r.lines().get(i).assessment());
            }
        }
    }

    private static List<Score> allScores(Gradebook book) {
        List<Score> all = new ArrayList<>();
        for (String learner : book.learnerIds()) {
            for (Assessment a : book.assessments()) {
                all.add(book.scoreOf(learner, a.id()));
            }
        }
        return all;
    }
}
