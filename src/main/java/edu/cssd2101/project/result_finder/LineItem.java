package edu.cssd2101.project.result_finder;

/**
 * One row of the explanation: an assessment, the score as recorded, and what happened to it.
 *
 * @param assessment the assessment
 * @param score the score exactly as recorded (a dropped score is still shown with its real value)
 * @param status how the calculation treated it
 * @author Koosha Shamdani
 */
public record LineItem(Assessment assessment, Score score, LineStatus status) {}
