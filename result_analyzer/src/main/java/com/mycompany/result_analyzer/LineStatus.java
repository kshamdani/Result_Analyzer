/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Enum.java to edit this template
 */
package com.mycompany.result_analyzer;

/** How one assessment was treated in one learner's calculation. */
public enum LineStatus {

    /** A recorded score (possibly zero) that counted. */
    COUNTED("counted"),

    /** A missing result that the policy replaced with a value, so it counted. */
    MISSING_SUBSTITUTED("missing, counted using the policy's substitute value"),

    /** A missing result that the policy left out of the calculation. */
    MISSING_EXCLUDED("missing, excluded from the calculation"),

    /** A result that was set aside by a drop lowest rule. The recorded score is unchanged. */
    DROPPED_LOWEST("dropped by drop lowest rule, not counted");

    private final String explanation;

    LineStatus(String explanation) {
        this.explanation = explanation;
    }

    /**
     * Explains the status in words for reports.
     *
     * @return a short phrase
     */
    public String explanation() {
        return explanation;
    }

    /**
     * Tells whether the assessment's weight was part of the total.
     *
     * @return true for COUNTED and MISSING_SUBSTITUTED
     */
    public boolean isIncluded() {
        return this == COUNTED || this == MISSING_SUBSTITUTED;
    }
}
