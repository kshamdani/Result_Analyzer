/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The same Gradebook calculated under several policies, kept together as an immutable snapshot.
 * It is the "policy comparison" extension: the Gradebook runs each Strategy once, and this type
 * only organises the results, so it contains no grading rules of its own.
 *
 * @param reports one report per policy, in the order the policies were given
 * @author Koosha Shamdani
 */
public record PolicyComparison(List<ResultReport> reports) {

    /**
     * Validates that the reports are comparable.
     *
     * @throws IllegalArgumentException if there are no reports, two share a policy name, or they
     *     cover different learners
     */
    public PolicyComparison {
        reports = List.copyOf(reports);
        if (reports.isEmpty()) {
            throw new IllegalArgumentException("At least one report is required");
        }
        Set<String> names = new HashSet<>();
        List<String> learners = learnerIdsOf(reports.get(0));
        for (ResultReport r : reports) {
            if (!names.add(r.policyName())) {
                throw new IllegalArgumentException("Two policies are named " + r.policyName());
            }
            if (!learnerIdsOf(r).equals(learners)) {
                throw new IllegalArgumentException("Reports cover different learners");
            }
        }
    }

    /**
     * Calculates the Gradebook under each policy.
     *
     * @param gradebook the Gradebook (its recorded scores are not changed)
     * @param policies one or more policies with distinct names
     * @return the comparison
     * @throws IllegalStateException if the Gradebook's weights are not complete
     * @throws IllegalArgumentException if no policies are given or names repeat
     */
    public static PolicyComparison of(Gradebook gradebook, List<? extends CalculationPolicy> policies) {
        List<ResultReport> reports = new ArrayList<>();
        for (CalculationPolicy policy : policies) {
            reports.add(gradebook.calculate(policy));
        }
        return new PolicyComparison(reports);
    }

    /**
     * Lists the policy names in order.
     *
     * @return the names
     */
    public List<String> policyNames() {
        return reports.stream().map(ResultReport::policyName).toList();
    }

    /**
     * Lists the learner ids in sorted order.
     *
     * @return the ids
     */
    public List<String> learnerIds() {
        return learnerIdsOf(reports.get(0));
    }

    /**
     * Looks up one learner's final percentage under one policy.
     *
     * @param learnerId a learner in the comparison
     * @param policyName a policy in the comparison
     * @return the percentage, or empty if no weight counted
     * @throws IllegalArgumentException if the learner or policy is unknown
     */
    public Optional<BigDecimal> finalPercent(String learnerId, String policyName) {
        for (ResultReport r : reports) {
            if (r.policyName().equals(policyName)) {
                for (LearnerResult result : r.results()) {
                    if (result.learnerId().equals(learnerId)) {
                        return result.finalPercent();
                    }
                }
                throw new IllegalArgumentException("Unknown learner " + learnerId);
            }
        }
        throw new IllegalArgumentException("Unknown policy " + policyName);
    }

    private static List<String> learnerIdsOf(ResultReport report) {
        return report.results().stream().map(LearnerResult::learnerId).toList();
    }
}
