package edu.cssd2101.project.result_finder;

/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

import static edu.cssd2101.project.result_finder.Fixtures.finalOf;
import static edu.cssd2101.project.result_finder.Fixtures.n;
import static edu.cssd2101.project.result_finder.Fixtures.statusOf;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The change challenge: drop the lowest result in one category. */
class DropLowestTest {

    private static WeightedPolicy dropOneQuiz(MissingWorkRule missing) {
        return new WeightedPolicy("drop", missing, RoundingRule.ONE_DECIMAL_HALF_UP,
                List.of(new DropLowestRule("quiz", 1)));
    }

    private static void scores(Gradebook book, String q1, String q2, String q3, String q4) {
        book.recordScore("SYN-001", "Q1", n(q1));
        book.recordScore("SYN-001", "Q2", n(q2));
        book.recordScore("SYN-001", "Q3", n(q3));
        book.recordScore("SYN-001", "Q4", n(q4));
    }

    @Test
    void theLowestScoreIsDroppedAndTheOthersAreRescaled() {
        Gradebook book = Fixtures.quizzes();
        scores(book, "10", "10", "10", "0"); // Q4 is lowest
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(report, "SYN-001", "Q4"));
        assertEquals("100.0", finalOf(report, "SYN-001")); // 3 perfect quizzes remain
        assertEquals("75", report.results().get(0).countedWeight().toPlainString());
        // Without the rule the same scores give 75.0
        assertEquals("75.0", finalOf(book.calculate(Fixtures.policy(MissingWorkRule.EXCLUDE)), "SYN-001"));
    }

    @Test
    void recordedScoresAreUnchangedByTheRule() {
        Gradebook book = Fixtures.quizzes();
        scores(book, "10", "10", "10", "2");
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(n("2"), ((Score.Recorded) book.scoreOf("SYN-001", "Q4")).value());
        // the report still shows the real value of the dropped score
        LineItem q4 = report.results().get(0).lines().get(3);
        assertEquals(Score.recorded(n("2")), q4.score());
    }

    @Test
    void rankingUsesFractionOfMaximumNotRawPoints() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(Fixtures.assessment("Q1", "quiz", "5", "50"));
        book.addAssessment(Fixtures.assessment("Q2", "quiz", "10", "50"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "Q1", n("4")); // 80%, fewer raw points
        book.recordScore("SYN-001", "Q2", n("7")); // 70%, more raw points
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(report, "SYN-001", "Q2"));
        assertEquals("80.0", finalOf(report, "SYN-001"));
    }

    @Test
    void tiesDropTheEarlierConfiguredAssessment() {
        Gradebook book = Fixtures.quizzes();
        scores(book, "5", "5", "5", "5"); // four way tie
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(report, "SYN-001", "Q1"));
        assertEquals(LineStatus.COUNTED, statusOf(report, "SYN-001", "Q2"));
        // and the answer is the same every time
        assertEquals(report, book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE)));
    }

    @Test
    void aMissingResultCountedAsZeroIsDroppedFirstButAnExcludedOneIsNotACandidate() {
        Gradebook book = Fixtures.quizzes();
        scores(book, "10", "10", "10", "9");
        book.markMissing("SYN-001", "Q1");
        ResultReport asZero = book.calculate(dropOneQuiz(MissingWorkRule.COUNT_AS_ZERO));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(asZero, "SYN-001", "Q1"));
        assertEquals("96.7", finalOf(asZero, "SYN-001")); // (10+10+9)/30
        ResultReport exclude = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.MISSING_EXCLUDED, statusOf(exclude, "SYN-001", "Q1"));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(exclude, "SYN-001", "Q4")); // 9/10 is the lowest left
        assertEquals("100.0", finalOf(exclude, "SYN-001"));
    }

    @Test
    void aCategoryNeverDropsBelowItsOwnSize() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(Fixtures.assessment("Q1", "quiz", "10", "100"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "Q1", n("3"));
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.COUNTED, statusOf(report, "SYN-001", "Q1"));
        assertEquals("30.0", finalOf(report, "SYN-001"));
    }

    @Test
    void otherCategoriesAreNotAffected() {
        Gradebook book = new Gradebook(n("100"));
        book.addAssessment(Fixtures.assessment("Q1", "quiz", "10", "25"));
        book.addAssessment(Fixtures.assessment("Q2", "quiz", "10", "25"));
        book.addAssessment(Fixtures.assessment("E1", "exam", "10", "50"));
        book.addLearner("SYN-001");
        book.recordScore("SYN-001", "Q1", n("10"));
        book.recordScore("SYN-001", "Q2", n("0"));
        book.recordScore("SYN-001", "E1", n("0")); // the lowest overall, but not a quiz
        ResultReport report = book.calculate(dropOneQuiz(MissingWorkRule.EXCLUDE));
        assertEquals(LineStatus.COUNTED, statusOf(report, "SYN-001", "E1"));
        assertEquals(LineStatus.DROPPED_LOWEST, statusOf(report, "SYN-001", "Q2"));
    }
}
