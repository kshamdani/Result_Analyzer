/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Drop the lowest results in one category. The rule only selects which assessments to
 * ignore; it never changes a score. The policy then leaves those assessments out of the weighted
 * total, so the recorded scores stay exactly as entered and only the report shows them as dropped.
 *
 * When it runs: after missing work has been handled (so a missing result counted as zero
 * is a candidate, and an excluded one is not) and before weights are added up.
 *
 * Ranking: by fraction of the maximum (earned divided by maximum), so a 4/5 quiz beats a
 * 7/10 quiz. Fractions are compared by cross-multiplication, which is exact (no division).
 *
 * Ties: the assessment configured earlier is dropped first. The sort is stable and the
 * candidates arrive in configuration order, so the answer never depends on hash order.
 *
 * Safety: if the category has no more than {@code count} candidates, nothing is dropped,
 * so a category can never vanish completely.
 *
 * @param category the category the rule applies to, such as "quiz"
 * @param count how many to drop, at least 1
 * @author Koosha Shamdani
 */
public record DropLowestRule(String category, int count) {

    /**
     * One assessment that could be dropped.
     *
     * @param assessment the assessment
     * @param earned the points that would count for it (recorded or substituted)
     */
    public record Candidate(Assessment assessment, BigDecimal earned) {}

    /**
     * Validates the rule.
     *
     * @throws IllegalArgumentException if the category is invalid or the count is below 1
     */
    public DropLowestRule {
        Ids.require(category, "Category");
        if (count < 1) {
            throw new IllegalArgumentException("Drop count must be at least 1");
        }
    }

    /**
     * Chooses which assessments to drop.
     *
     * @param candidates every countable assessment, in configuration order
     * @return the ids to drop, in the order they were chosen
     */
    public Set<String> select(List<Candidate> candidates) {
        List<Candidate> inCategory = new ArrayList<>();
        for (Candidate c : candidates) {
            if (c.assessment().category().equals(category)) {
                inCategory.add(c);
            }
        }
        Set<String> dropped = new LinkedHashSet<>();
        if (inCategory.size() <= count) {
            return dropped;
        }
        // earned_a / max_a  versus  earned_b / max_b  becomes  earned_a * max_b  versus  earned_b * max_a
        inCategory.sort(
                (a, b) ->
                        a.earned()
                                .multiply(b.assessment().maxScore())
                                .compareTo(b.earned().multiply(a.assessment().maxScore())));
        for (int i = 0; i < count; i++) {
            dropped.add(inCategory.get(i).assessment().id());
        }
        return dropped;
    }

    /**
     * Describes the rule in words for reports.
     *
     * @return a short sentence fragment
     */
    public String description() {
        return "drops the lowest " + count + " in category " + category;
    }
}
