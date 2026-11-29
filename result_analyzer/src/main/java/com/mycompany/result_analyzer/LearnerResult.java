/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * The outcome for one learner: the final percentage and every line that explains it.
 *
 * @param learnerId the learner
 * @param lines one line per configured assessment, in configuration order
 * @param countedWeight the total weight that took part in the percentage
 * @param finalPercent the rounded percentage, or empty if no weight counted at all
 * @author Koosha Shamdani
 */
public record LearnerResult(
        String learnerId,
        List<LineItem> lines,
        BigDecimal countedWeight,
        Optional<BigDecimal> finalPercent) {

    /** Makes the line list unmodifiable so a result can never change after it is built. */
    public LearnerResult {
        lines = List.copyOf(lines);
    }
}
