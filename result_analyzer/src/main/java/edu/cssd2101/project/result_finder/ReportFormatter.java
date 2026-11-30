/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package edu.cssd2101.project.result_finder;

public interface ReportFormatter {

    /**
     * Formats a report. Must be a pure function: the same report always gives the same output.
     *
     * @param report the report to present
     * @return the formatted text
     */
    String format(ResultReport report);
}
