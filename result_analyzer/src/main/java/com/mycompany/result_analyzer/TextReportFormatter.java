/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.math.BigDecimal;
import java.util.Locale;

/**
 * Plain-text explanation of a report. Learners appear in id order and assessments in configuration
 * order (both fixed by the Gradebook's sorted and insertion-ordered maps), so the output is stable.
 * Uses Locale.ROOT and "\n".
 */
public final class TextReportFormatter implements ReportFormatter {

    /** Creates a formatter. It has no state, so one instance can be shared. */
    public TextReportFormatter() {}

    @Override
    public String format(ResultReport report) {
        
        return null;
    }

    // 100 prints as "100", not "1E+2"; 2.50 prints as "2.5".
    private static String plain(BigDecimal value) {
        return null;
    }
}
