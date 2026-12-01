/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package edu.cssd2101.project.result_finder;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * All earlier arithmetic uses 34 significant digits (MathContext.DECIMAL128), which is working
 * precision and not a grading decision. Line items are never rounded.
 *
 * @param scale digits kept after the decimal point, 0 to 6
 * @param mode how ties and remainders are resolved, for example HALF_UP
 * @author Koosha Shamdani
 */
public record RoundingRule(int scale, RoundingMode mode) {

    /** One decimal place, halves rounded up: 84.95 becomes 85.0. */
    public static final RoundingRule ONE_DECIMAL_HALF_UP = new RoundingRule(1, RoundingMode.HALF_UP);

    /**
     * Validates the rule.
     *
     * @throws IllegalArgumentException if the scale is outside 0 to 6 or the mode is missing or
     *     UNNECESSARY (which would throw during calculation)
     */
    public RoundingRule {
        if (scale < 0 || scale > 6) {
            throw new IllegalArgumentException("Scale must be 0 to 6");
        }
        if (mode == null || mode == RoundingMode.UNNECESSARY) {
            throw new IllegalArgumentException("A real rounding mode is required");
        }
    }

    /**
     * Rounds the exact quotient numerator / denominator. {@link BigDecimal#divide(BigDecimal, int,
     * RoundingMode)} rounds the true mathematical quotient once, so no earlier rounding can push a
     * value that is exactly on a tie to the wrong side.
     *
     * @param numerator the exact numerator
     * @param denominator the exact denominator, greater than zero
     * @return the quotient with this rule's scale and mode applied
     * @throws ArithmeticException if the denominator is zero
     */
    public BigDecimal round(BigDecimal numerator, BigDecimal denominator) {
        return numerator.divide(denominator, scale, mode);
    }

    /**
     * Describes the rule in words for reports.
     *
     * @return a short sentence fragment
     */
    public String description() {
        return "rounded once, to " + scale + " decimal place(s) using " + mode
                + ", at the final percentage only";
    }
}
