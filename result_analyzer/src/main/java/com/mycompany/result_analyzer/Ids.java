/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.util.regex.Pattern; 
/**
 *Shared validation for the identifiers used as map keys (learners, assessments, categories).
 * @author Koosha Shamdani
 */
final class Ids {
    
    private static final Pattern ID = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,31}");
    private Ids(){} 
    
    /**
     * Check one identifier.
     * 
     * @param value is the text to check
     * @param what is a label used in the error message, for example,"Learner id"
     * @return the same value, so the call can be used inside an assignment
     * @throws IllegalArguementException if the value is null or has the wrong shape.
     */
    static String require (String value, String what){
        if (value == null) {
            throw new IllegalArgumentException(what + " is required");
        }
        if (!ID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    what + " must be 1 to 32 letters, digits, '_' or '-': \"" + value + "\"");
        }
        return value;
    }
}
