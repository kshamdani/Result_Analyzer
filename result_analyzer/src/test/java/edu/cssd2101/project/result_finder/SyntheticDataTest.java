/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/** Generated data is repeatable, invented, in range, and forms a valid configuration. */
class SyntheticDataTest {

    @Test
    void theSameSeedGivesTheSameReport() {
        ReportFormatter f = new TextReportFormatter();
        WeightedPolicy p = Fixtures.policy(MissingWorkRule.EXCLUDE);
        assertEquals(f.format(SyntheticData.generate(5, 7L).calculate(p)),
                f.format(SyntheticData.generate(5, 7L).calculate(p)));
    }

    @Test
    void learnersUseInventedIdsAndScoresStayInRange() {
        Gradebook book = SyntheticData.generate(20, 1L);
        assertTrue(book.isConfigurationComplete());
        assertEquals(20, book.learnerIds().size());
        for (String learner : book.learnerIds()) {
            assertTrue(learner.startsWith("SYN-"));
            for (Assessment a : book.assessments()) {
                if (book.scoreOf(learner, a.id()) instanceof Score.Recorded r) {
                    assertTrue(r.value().compareTo(a.maxScore()) <= 0);
                    assertTrue(r.value().signum() >= 0);
                }
            }
        }
    }

    @Test
    void sampleWeightsTotalOneHundred() {
        BigDecimal total = BigDecimal.ZERO;
        for (Assessment a : SyntheticData.sampleAssessments()) {
            total = total.add(a.weight());
        }
        assertEquals(0, total.compareTo(BigDecimal.valueOf(100)));
    }
}
