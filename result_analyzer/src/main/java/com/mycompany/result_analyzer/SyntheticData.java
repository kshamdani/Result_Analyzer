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
        return null; 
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
        return null; 
    }

    private static Assessment assessment(String id, String category, int max, int weight) {
        return null; 
    }
}
