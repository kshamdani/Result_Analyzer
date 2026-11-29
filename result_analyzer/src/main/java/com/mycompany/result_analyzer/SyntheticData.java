/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Random;

/**
 * Builds invented data only. Learner ids are "SYN-001", "SYN-002", ... and scores come from a
 * seeded random generator, so the same seed always gives the same data. No real student records
 * are ever used (course privacy boundary).
 */
public final class SyntheticData {

    private SyntheticData() {}

    /**
     * Creates the demonstration course: 3 quizzes (5 each), 3 assignments (10 each), a midterm
     * (25) and a final exam (30), totalling 100.
     *
     * @return the assessments in configuration order
     */
    public static List<Assessment> sampleAssessments() {
        return List.of(
                assessment("Q1", "quiz", 10, 5),
                assessment("Q2", "quiz", 10, 5),
                assessment("Q3", "quiz", 10, 5),
                assessment("A1", "assignment", 100, 10),
                assessment("A2", "assignment", 100, 10),
                assessment("A3", "assignment", 100, 10),
                assessment("MIDTERM", "exam", 50, 25),
                assessment("FINAL", "exam", 100, 30));
    }

    /**
     * Creates a Gradebook with the sample assessments and generated learners. About one result in
     * ten is left missing; every other score is a multiple of 0.1 within range.
     *
     * @param learners how many learners to create, 0 or more
     * @param seed the random seed
     * @return a ready Gradebook with a required total weight of 100
     */
    public static Gradebook generate(int learners, long seed) {
        Gradebook book = new Gradebook(BigDecimal.valueOf(100));
        for (Assessment a : sampleAssessments()) {
            book.addAssessment(a);
        }
        Random random = new Random(seed);
        for (int i = 1; i <= learners; i++) {
            String id = String.format("SYN-%03d", i);
            book.addLearner(id);
            for (Assessment a : book.assessments()) {
                if (random.nextInt(10) == 0) {
                    book.markMissing(id, a.id());
                } else {
                    int tenths = random.nextInt(a.maxScore().movePointRight(1).intValueExact() + 1);
                    book.recordScore(id, a.id(), BigDecimal.valueOf(tenths, 1));
                }
            }
        }
        return book;
    }

    private static Assessment assessment(String id, String category, int max, int weight) {
        return new Assessment(id, category, BigDecimal.valueOf(max), BigDecimal.valueOf(weight));
    }
}
