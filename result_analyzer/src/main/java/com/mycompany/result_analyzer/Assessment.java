/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal; 
/**
 * One configured piece of assessed work. An Assessment is immutable, so a Gradebook can hand it out
 * freely without anyone being able to change a maximum score or a weight behind its back.
 *
 * @param id unique identifier such as "Q1" (1 to 32 letters, digits, '_' or '-')
 * @param category grouping used by rules such as drop lowest, for example "quiz"
 * @param maxScore the highest score a learner can earn, greater than zero
 * @param weight this assessment's share of the course total, greater than zero
 * @author Koosha Shamdani
 */
public record Assessment(String id, String category, BigDecimal maxScore, BigDecimal weight) {

    /**
     * Checks every field each time an Assessment is created, so an invalid one cannot exist.
     *
     * @throws IllegalArgumentException if any field breaks the rules
     */
    public Assessment{
        Ids.require(id, "Assessment id");
        Ids.require(category, "Category");
        if (maxScore == null || maxScore.signum() <= 0) {
            throw new IllegalArgumentException("Maximum score must be greater than zero");
        }
        if (weight == null || weight.signum() <= 0) {
            throw new IllegalArgumentException("Weight must be greater than zero");
        }
    }
}
