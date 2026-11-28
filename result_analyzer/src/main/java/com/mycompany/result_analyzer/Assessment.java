/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal; 
/**
 *
 * @author ks78
 */
public record Assessment(String id, String category, BigDecimal maxScore, BigDecimal Weight) {

    public Assessment{
        
    }
}
