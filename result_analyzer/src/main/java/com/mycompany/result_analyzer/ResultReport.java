/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.List;

/**
 * An immutable snapshot of one calculation run. Because every component is immutable, formatting
 * the same report twice always gives the same text, and a report can be kept as evidence while the
 * Gradebook goes on changing.
 *
 * @param policyName the name of the policy used
 * @param policyDescription the policy's rules in words
 * @param requiredTotalWeight the total the weights had to reach
 * @param results one result per learner, sorted by learner id
 * @author Koosha Shamdani
 */
public record ResultReport(
        String policyName,
        String policyDescription,
        BigDecimal requiredTotalWeight,
        List<LearnerResult> results) {

    /** Makes the result list unmodifiable. */
    public ResultReport {
        results = List.copyOf(results);
    }
}
