/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The standard weighted total policy. It is built by composition from three small strategies:
 * a {@link MissingWorkRule}, a {@link RoundingRule} and zero or more {@link DropLowestRule}s. Two
 * differently configured WeightedPolicy objects are therefore two different calculation policies
 * that can be compared on the same Gradebook.
 *
 * Formula: percent = 100 x (sum of weight x earned / max over counted assessments) / (sum of
 * weight over counted assessments). With no missing work and no drops the counted weight equals
 * the total, so this is the ordinary weighted average.
 */
public final class WeightedPolicy implements CalculationPolicy {

    // Working precision only. This is not a grading rounding step: see RoundingRule.
    private static final MathContext WORKING = MathContext.DECIMAL128;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final String name;
    private final MissingWorkRule missingRule;
    private final RoundingRule rounding;
    private final List<DropLowestRule> dropRules;

    /**
     * Creates a policy with drop lowest rules.
     *
     * @param name a non blank name for reports
     * @param missingRule how missing work is treated
     * @param rounding the one rounding step applied to the final percentage
     * @param dropRules drop lowest rules, at most one per category
     * @throws IllegalArgumentException if anything is null or two rules share a category
     */
    public WeightedPolicy(
            String name,
            MissingWorkRule missingRule,
            RoundingRule rounding,
            List<DropLowestRule> dropRules) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Policy name is required");
        }
        if (missingRule == null || rounding == null || dropRules == null) {
            throw new IllegalArgumentException("Missing rule, rounding and drop rules are required");
        }
        Set<String> categories = new HashSet<>();
        for (DropLowestRule rule : dropRules) {
            if (!categories.add(rule.category())) {
                throw new IllegalArgumentException(
                        "Two drop rules for category " + rule.category());
            }
        }
        this.name = name.strip();
        this.missingRule = missingRule;
        this.rounding = rounding;
        this.dropRules = List.copyOf(dropRules);
    }

    /**
     * Creates a policy with no drop lowest rules.
     *
     * @param name a non blank name for reports
     * @param missingRule how missing work is treated
     * @param rounding the one rounding step applied to the final percentage
     */
    public WeightedPolicy(String name, MissingWorkRule missingRule, RoundingRule rounding) {
        this(name, missingRule, rounding, List.of());
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String description() {
        StringBuilder text = new StringBuilder(missingRule.description());
        for (DropLowestRule rule : dropRules) {
            text.append("; ").append(rule.description());
        }
        return text.append("; ").append(rounding.description()).toString();
    }

    @Override
    public LearnerResult calculate(LearnerRecord record, List<Assessment> assessments) {
        // Step 1: decide, per assessment, whether it has a value to count.
        List<DropLowestRule.Candidate> candidates = new ArrayList<>();
        Map<String, LineStatus> statuses = new HashMap<>();
        for (Assessment a : assessments) {
            switch (record.scoreFor(a.id())) {
                case Score.Recorded r -> {
                    candidates.add(new DropLowestRule.Candidate(a, r.value()));
                    statuses.put(a.id(), LineStatus.COUNTED);
                }
                case Score.Missing m -> {
                    Optional<BigDecimal> substitute = missingRule.substitute(a);
                    if (substitute.isPresent()) {
                        candidates.add(new DropLowestRule.Candidate(a, substitute.get()));
                        statuses.put(a.id(), LineStatus.MISSING_SUBSTITUTED);
                    } else {
                        statuses.put(a.id(), LineStatus.MISSING_EXCLUDED);
                    }
                }
            }
        }

        // Step 2: let each drop rule set aside its lowest candidates. Scores are not touched.
        Set<String> dropped = new HashSet<>();
        for (DropLowestRule rule : dropRules) {
            dropped.addAll(rule.select(candidates));
        }
        for (String id : dropped) {
            statuses.put(id, LineStatus.DROPPED_LOWEST);
        }

        // Step 3: weighted sum over what is left, at working precision (no rounding yet).
        BigDecimal countedWeight = BigDecimal.ZERO;
        BigDecimal weightedFractions = BigDecimal.ZERO;
        for (DropLowestRule.Candidate c : candidates) {
            if (dropped.contains(c.assessment().id())) {
                continue;
            }
            BigDecimal weight = c.assessment().weight();
            countedWeight = countedWeight.add(weight);
            weightedFractions =
                    weightedFractions.add(
                            weight.multiply(c.earned()).divide(c.assessment().maxScore(), WORKING));
        }

        // Step 4: the one rounding boundary.
        Optional<BigDecimal> finalPercent = Optional.empty();
        if (countedWeight.signum() > 0) {
            BigDecimal exact = weightedFractions.multiply(HUNDRED).divide(countedWeight, WORKING);
            finalPercent = Optional.of(rounding.apply(exact));
        }

        List<LineItem> lines = new ArrayList<>();
        for (Assessment a : assessments) {
            lines.add(new LineItem(a, record.scoreFor(a.id()), statuses.get(a.id())));
        }
        return new LearnerResult(record.learnerId(), lines, countedWeight, finalPercent);
    }
}
