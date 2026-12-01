/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package edu.cssd2101.project.result_finder;

import java.math.BigDecimal;

/** Small builders shared by the tests. Everything here is invented data. */
final class Fixtures {

    private Fixtures() {}

    static BigDecimal n(String text) {
        return new BigDecimal(text);
    }

    static Assessment assessment(String id, String category, String max, String weight) {
        return new Assessment(id, category, n(max), n(weight));
    }

    /** Two assessments: E1 (max 10, weight 40) and E2 (max 50, weight 60), total 100. */
    static Gradebook twoAssessments() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(assessment("E1", "exam", "10", "40"));
        book.addAssessment(assessment("E2", "exam", "50", "60"));
        book.addLearner("SYN-001");
        return book;
    }

    /** Four quizzes of equal weight (max 10, weight 25 each). */
    static Gradebook quizzes() {
        Gradebook book = new Gradebook(n("100"));
        for (String id : new String[] {"Q1", "Q2", "Q3", "Q4"}) {
            book.addAssessment(assessment(id, "quiz", "10", "25"));
        }
        book.addLearner("SYN-001");
        return book;
    }

    static WeightedPolicy policy(MissingWorkRule rule) {
        return new WeightedPolicy("test", rule, RoundingRule.ONE_DECIMAL_HALF_UP);
    }

    static String finalOf(ResultReport report, String learnerId) {
        for (LearnerResult r : report.results()) {
            if (r.learnerId().equals(learnerId)) {
                return r.finalPercent().map(BigDecimal::toPlainString).orElse("none");
            }
        }
        throw new AssertionError("no result for " + learnerId);
    }

    static LineStatus statusOf(ResultReport report, String learnerId, String assessmentId) {
        for (LearnerResult r : report.results()) {
            if (r.learnerId().equals(learnerId)) {
                for (LineItem line : r.lines()) {
                    if (line.assessment().id().equals(assessmentId)) {
                        return line.status();
                    }
                }
            }
        }
        throw new AssertionError("no line for " + learnerId + "/" + assessmentId);
    }
}
