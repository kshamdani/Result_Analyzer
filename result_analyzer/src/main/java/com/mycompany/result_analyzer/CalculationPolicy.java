/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.util.List;

/**
 * Strategy for turning one learner's scores into a result. The Gradebook depends only on this
 * interface, so policies can be swapped and compared without any conditionals on the policy kind
 * appearing in Gradebook, Assessment or the formatter.
 * @author Koosha Shamdani
 */
public interface CalculationPolicy {

    /**
     * Names the policy for reports and comparison tables.
     *
     * @return a short name
     */
    String name();

    /**
     * Describes every rule the policy applies, in words.
     *
     * @return a sentence for the report header
     */
    String description();

    /**
     * Calculates one learner's result. Must not change its arguments.
     *
     * @param record a snapshot of the learner's scores
     * @param assessments the configured assessments in configuration order
     * @return the learner's explained result
     */
    LearnerResult calculate(LearnerRecord record, List<Assessment> assessments);
}
