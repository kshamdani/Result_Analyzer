/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

/**
 * One row of the explanation: an assessment, the score as recorded, and what happened to it.
 *
 * @param assessment the assessment
 * @param score the score exactly as recorded (a dropped score is still shown with its real value)
 * @param status how the calculation treated it
 * @author Koosha Shamdani
 */
public record LineItem(Assessment assessment, Score score, LineStatus status) {}
