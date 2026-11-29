/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;

/**
 * The state of one learner's result for one assessment. It is either a {@link Recorded} number
 * (which may be zero) or {@link #MISSING}. Using two separate types means "no work handed in" can
 * never be confused with "handed in and earned 0".
 */
public sealed interface Score {

    /** The one shared "no result" value. */
    Score MISSING = new Missing();

    /**
     * Creates a recorded score.
     *
     * @param value the points earned, zero or more
     * @return a recorded score
     * @throws IllegalArgumentException if the value is null or negative
     */
    static Score recorded(BigDecimal value) {
        return new Recorded(value);
    }

    /**
     * A real result. Zero is a legitimate value here.
     *
     * @param value points earned, never negative (the upper limit is checked by the Gradebook,
     *     which knows the assessment's maximum)
     */
    record Recorded(BigDecimal value) implements Score {

        /**
         * Rejects null and negative values.
         *
         * @throws IllegalArgumentException if the value is null or negative
         */
        public Recorded {
            if (value == null) {
                throw new IllegalArgumentException("Score value is required");
            }
            if (value.signum() < 0) {
                throw new IllegalArgumentException("Score cannot be negative");
            }
        }
    }

    /** No result has been recorded. How this counts is decided by the calculation policy. */
    record Missing() implements Score {}
}
