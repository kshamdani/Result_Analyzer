package edu.cssd2101.project.result_finder;

/**
 * Turns a finished {@link ResultReport} into text. Formatters only read the
 * report, they never calculate.
 * A new output style (CSV, HTML) cannot affect any grade.
 * @author Koosha Shamdani
 */
public interface ReportFormatter {

    /**
     * Formats a report. Must be a pure function: the same report always gives the same output.
     *
     * @param report the report to present
     * @return the formatted text
     */
    String format(ResultReport report);
}
