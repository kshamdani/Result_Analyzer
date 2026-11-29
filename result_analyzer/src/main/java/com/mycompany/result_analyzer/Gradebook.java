/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Owns the configured assessments and every learner's scores, and protects their invariants:
 * 
 *   assessment ids are unique and total weight never exceeds the required total;
 *   a recorded score is between 0 and the assessment's maximum, inclusive;
 *   missing is stored as {@link Score#MISSING}, never as zero;
 *   results are calculated only when the weights add up to exactly the required total;
 *   every mutating method checks everything first and changes state last, so a rejected call
 *       leaves the Gradebook exactly as it was.
 *
 * Collections: assessments are a {@link LinkedHashMap} (configuration order is the report's
 * column order); learners are a {@link TreeMap} (reports list learners in id order). Both are keyed
 * by immutable String ids. Not thread-safe: use from one thread, or synchronise externally.
 * @author Koosha Shamdani
 */
public final class Gradebook {

    private final BigDecimal requiredTotalWeight;
    private final Map<String, Assessment> assessments = new LinkedHashMap<>();
    private final Map<String, Map<String, Score>> scoresByLearner = new TreeMap<>();

    /**
     * Creates an empty Gradebook.
     *
     * @param requiredTotalWeight the total the weights must reach before calculation, normally 100
     * @throws IllegalArgumentException if it is null or not above zero
     */
    public Gradebook(BigDecimal requiredTotalWeight) {
        if (requiredTotalWeight == null || requiredTotalWeight.signum() <= 0) {
            throw new IllegalArgumentException("Required total weight must be greater than zero");
        }
        this.requiredTotalWeight = requiredTotalWeight;
    }

    /**
     * Returns the total weight the assessments must reach.
     *
     * @return the required total
     */
    public BigDecimal requiredTotalWeight() {
        return requiredTotalWeight;
    }

    /**
     * Adds an assessment.
     *
     * @param assessment the assessment to add
     * @throws IllegalArgumentException if it is null, its id is already used, or adding it would
     *     push the total weight above the required total
     */
    public void addAssessment(Assessment assessment) {
        if (assessment == null) {
            throw new IllegalArgumentException("Assessment is required");
        }
        if (assessments.containsKey(assessment.id())) {
            throw new IllegalArgumentException("Duplicate assessment id " + assessment.id());
        }
        if (totalWeight().add(assessment.weight()).compareTo(requiredTotalWeight) > 0) {
            throw new IllegalArgumentException(
                    "Adding " + assessment.id() + " would exceed the required total weight of "
                            + requiredTotalWeight.stripTrailingZeros().toPlainString());
        }
        assessments.put(assessment.id(), assessment);
    }

    /**
     * Returns the configured assessments in configuration order.
     *
     * @return an unmodifiable copy
     */
    public List<Assessment> assessments() {
        return List.copyOf(assessments.values());
    }

    /**
     * Adds a learner with no results yet.
     *
     * @param learnerId a synthetic id such as "SYN-001"
     * @throws IllegalArgumentException if the id is invalid or already used
     */
    public void addLearner(String learnerId) {
        Ids.require(learnerId, "Learner id");
        if (scoresByLearner.containsKey(learnerId)) {
            throw new IllegalArgumentException("Duplicate learner id " + learnerId);
        }
        scoresByLearner.put(learnerId, new HashMap<>());
    }

    /**
     * Returns the learner ids in sorted order.
     *
     * @return an unmodifiable copy
     */
    public List<String> learnerIds() {
        return List.copyOf(scoresByLearner.keySet());
    }

    /**
     * Records a score, replacing any earlier result (recorded or missing) for that pair.
     *
     * @param learnerId an existing learner
     * @param assessmentId an existing assessment
     * @param points the points earned, from 0 up to and including the assessment's maximum
     * @throws IllegalArgumentException if either id is unknown or the points are out of range
     */
    public void recordScore(String learnerId, String assessmentId, BigDecimal points) {
        Map<String, Score> learner = learner(learnerId);
        Assessment assessment = assessment(assessmentId);
        Score score = Score.recorded(points); // rejects null and negatives
        if (points.compareTo(assessment.maxScore()) > 0) {
            throw new IllegalArgumentException(
                    "Score " + points.toPlainString() + " is above the maximum "
                            + assessment.maxScore().toPlainString() + " for " + assessmentId);
        }
        learner.put(assessmentId, score);
    }

    /**
     * Marks a result as missing, replacing any earlier result for that pair.
     *
     * @param learnerId an existing learner
     * @param assessmentId an existing assessment
     * @throws IllegalArgumentException if either id is unknown
     */
    public void markMissing(String learnerId, String assessmentId) {
        Map<String, Score> learner = learner(learnerId);
        assessment(assessmentId);
        learner.put(assessmentId, Score.MISSING);
    }

    /**
     * Reads one result. A pair that was never recorded reads as missing.
     *
     * @param learnerId an existing learner
     * @param assessmentId an existing assessment
     * @return the recorded score or {@link Score#MISSING}
     * @throws IllegalArgumentException if either id is unknown
     */
    public Score scoreOf(String learnerId, String assessmentId) {
        Map<String, Score> learner = learner(learnerId);
        assessment(assessmentId);
        return learner.getOrDefault(assessmentId, Score.MISSING);
    }

    /**
     * Adds up the configured weights.
     *
     * @return the current total weight
     */
    public BigDecimal totalWeight() {
        BigDecimal total = BigDecimal.ZERO;
        for (Assessment a : assessments.values()) {
            total = total.add(a.weight());
        }
        return total;
    }

    /**
     * Tells whether the weights add up to exactly the required total.
     *
     * @return true if results may be calculated
     */
    public boolean isConfigurationComplete() {
        return totalWeight().compareTo(requiredTotalWeight) == 0;
    }

    /**
     * Calculates every learner's result under a policy and returns an immutable report. Recorded
     * scores are not changed; policies only ever see immutable snapshots.
     *
     * @param policy the calculation policy
     * @return the report, learners sorted by id
     * @throws IllegalStateException if the weights do not add up to the required total
     */
    public ResultReport calculate(CalculationPolicy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("Policy is required");
        }
        if (!isConfigurationComplete()) {
            throw new IllegalStateException(
                    "Assessment weights total " + totalWeight().stripTrailingZeros().toPlainString()
                            + " but must total "
                            + requiredTotalWeight.stripTrailingZeros().toPlainString());
        }
        List<Assessment> configured = assessments();
        List<LearnerResult> results = new ArrayList<>();
        for (Map.Entry<String, Map<String, Score>> e : scoresByLearner.entrySet()) {
            results.add(policy.calculate(new LearnerRecord(e.getKey(), e.getValue()), configured));
        }
        return new ResultReport(
                policy.name(), policy.description(), requiredTotalWeight, results);
    }

    private Map<String, Score> learner(String learnerId) {
        Map<String, Score> learner = scoresByLearner.get(learnerId);
        if (learner == null) {
            throw new IllegalArgumentException("Unknown learner " + learnerId);
        }
        return learner;
    }

    private Assessment assessment(String assessmentId) {
        Assessment assessment = assessments.get(assessmentId);
        if (assessment == null) {
            throw new IllegalArgumentException("Unknown assessment " + assessmentId);
        }
        return assessment;
    }
}
