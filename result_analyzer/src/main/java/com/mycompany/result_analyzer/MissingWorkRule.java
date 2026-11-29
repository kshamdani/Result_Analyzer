/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Strategy for what a missing result is worth. Each constant supplies its own behaviour, so the
 * calculation never needs an if/else chain on "which kind of missing rule is this".
 */
public enum MissingWorkRule {

    /** A missing result earns zero points but its weight still counts. */
    COUNT_AS_ZERO("missing work counts as zero") {
        @Override
        public Optional<BigDecimal> substitute(Assessment assessment) {
            return Optional.of(BigDecimal.ZERO);
        }
    },

    /** A missing result is left out and the remaining weights are rescaled to fill 100%. */
    EXCLUDE("missing work is excluded and the remaining weight is rescaled") {
        @Override
        public Optional<BigDecimal> substitute(Assessment assessment) {
            return Optional.empty();
        }
    };

    private final String description;

    MissingWorkRule(String description) {
        this.description = description;
    }

    /**
     * Describes the rule in words for reports.
     *
     * @return a short sentence fragment
     */
    public String description() {
        return description;
    }

    /**
     * Decides what a missing result is worth.
     *
     * @param assessment the assessment with no result
     * @return the points to count instead, or empty if the assessment should be left out entirely
     */
    public abstract Optional<BigDecimal> substitute(Assessment assessment);
}
