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
 * Drop the lowest results in one category. The rule only <em>selects</em> which assessments to
 * ignore; it never changes a score. The policy then leaves those assessments out of the weighted
 * total, so the recorded scores stay exactly as entered and only the report shows them as dropped.
 *
 * <p><b>When it runs:</b> after missing work has been handled (so a missing result counted as zero
 * is a candidate, and an excluded one is not) and before weights are added up.
 *
 * <p><b>Ranking:</b> by fraction of the maximum (earned divided by maximum), so a 4/5 quiz beats a
 * 7/10 quiz. Fractions are compared by cross-multiplication, which is exact (no division).
 *
 * <p><b>Ties:</b> the assessment configured earlier is dropped first. The sort is stable and the
 * candidates arrive in configuration order, so the answer never depends on hash order.
 *
 * <p><b>Safety:</b> if the category has no more than {@code count} candidates, nothing is dropped,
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
    }

    /**
     * Chooses which assessments to drop.
     *
     * @param candidates every countable assessment, in configuration order
     * @return the ids to drop, in the order they were chosen
     */
    public Set<String> select(List<Candidate> candidates) {
        
        return null;
    }

    /**
     * Describes the rule in words for reports.
     *
     * @return a short sentence fragment
     */
    public String description() {
       return null; 
    }
}
