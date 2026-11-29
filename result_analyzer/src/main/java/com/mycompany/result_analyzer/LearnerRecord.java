/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * An immutable snapshot of one synthetic learner's scores. Calculation policies receive this, never
 * the Gradebook's own mutable maps, so a policy cannot change recorded scores even by accident.
 *
 * @param learnerId the invented learner identifier, such as "SYN-001"
 * @param scores scores keyed by assessment id; an assessment that is absent counts as missing
 * @author Koosha Shamdani
 */
public record LearnerRecord(String learnerId, Map<String, Score> scores) {

    /**
     * Validates the id and makes a private, unmodifiable copy of the scores.
     *
     * @throws IllegalArgumentException if the id is invalid or the map has a null key or value
     */
 public LearnerRecord {
        Ids.require(learnerId, "Learner id");
        if (scores == null) {
            throw new IllegalArgumentException("Scores are required");
        }
        Map<String, Score> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Score> e : scores.entrySet()) {
            copy.put(
                    Objects.requireNonNull(e.getKey(), "assessment id"),
                    Objects.requireNonNull(e.getValue(), "score"));
        }
        scores = Collections.unmodifiableMap(copy);
    }

    /**
     * Looks up the score for one assessment.
     *
     * @param assessmentId the assessment's id
     * @return the recorded score, or {@link Score#MISSING} if nothing was recorded
     */
    public Score scoreFor(String assessmentId) {
        return scores.getOrDefault(assessmentId, Score.MISSING);
    }
}
