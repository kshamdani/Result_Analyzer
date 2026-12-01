/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static edu.cssd2101.project.result_finder.Fixtures.n;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Contracts of the small immutable value types. */
class ValuesTest {

    @Test
    void assessmentRejectsBadFields() {
        assertThrows(IllegalArgumentException.class, () -> new Assessment("bad id", "quiz", n("10"), n("5")));
        assertThrows(IllegalArgumentException.class, () -> new Assessment(null, "quiz", n("10"), n("5")));
        assertThrows(IllegalArgumentException.class, () -> new Assessment("Q1", "a,b", n("10"), n("5")));
        assertThrows(IllegalArgumentException.class, () -> new Assessment("Q1", "quiz", n("0"), n("5")));
        assertThrows(IllegalArgumentException.class, () -> new Assessment("Q1", "quiz", n("10"), n("0")));
        assertThrows(IllegalArgumentException.class, () -> new Assessment("Q1", "quiz", n("10"), null));
        assertThrows(IllegalArgumentException.class, () -> new Assessment("x".repeat(33), "quiz", n("10"), n("5")));
    }

    @Test
    void zeroAndMissingAreDifferentValues() {
        Score zero = Score.recorded(n("0"));
        assertNotEquals(zero, Score.MISSING);
        assertEquals(Score.MISSING, new Score.Missing());
    }

    @Test
    void recordedScoreRejectsNegativeAndNull() {
        assertThrows(IllegalArgumentException.class, () -> Score.recorded(n("-0.1")));
        assertThrows(IllegalArgumentException.class, () -> Score.recorded(null));
    }

    @Test
    void learnerRecordIsADefensiveCopy() {
        Map<String, Score> source = new java.util.HashMap<>();
        source.put("Q1", Score.recorded(n("5")));
        LearnerRecord record = new LearnerRecord("SYN-001", source);
        source.put("Q2", Score.recorded(n("9")));
        assertEquals(Score.MISSING, record.scoreFor("Q2"));
        assertThrows(UnsupportedOperationException.class, () -> record.scores().put("Q3", Score.MISSING));
    }

    @Test
    void roundingRuleValidatesItsInputs() {
        assertThrows(IllegalArgumentException.class, () -> new RoundingRule(-1, RoundingMode.HALF_UP));
        assertThrows(IllegalArgumentException.class, () -> new RoundingRule(7, RoundingMode.HALF_UP));
        assertThrows(IllegalArgumentException.class, () -> new RoundingRule(1, RoundingMode.UNNECESSARY));
        assertThrows(IllegalArgumentException.class, () -> new RoundingRule(1, null));
    }

    @Test
    void dropRuleValidatesItsInputs() {
        assertThrows(IllegalArgumentException.class, () -> new DropLowestRule("quiz", 0));
        assertThrows(IllegalArgumentException.class, () -> new DropLowestRule("", 1));
    }

    @Test
    void policyRejectsTwoDropRulesForOneCategory() {
        List<DropLowestRule> rules = List.of(new DropLowestRule("quiz", 1), new DropLowestRule("quiz", 2));
        assertThrows(
                IllegalArgumentException.class,
                () -> new WeightedPolicy("p", MissingWorkRule.EXCLUDE, RoundingRule.ONE_DECIMAL_HALF_UP, rules));
    }

    @Test
    void lineStatusSaysWhichStatusesTookPartInTheTotal() {
        assertTrue(LineStatus.COUNTED.isIncluded());
        assertTrue(LineStatus.MISSING_SUBSTITUTED.isIncluded());
        assertFalse(LineStatus.MISSING_EXCLUDED.isIncluded());
        assertFalse(LineStatus.DROPPED_LOWEST.isIncluded());
        for (LineStatus status : LineStatus.values()) {
            assertFalse(status.explanation().isBlank());
        }
    }
}