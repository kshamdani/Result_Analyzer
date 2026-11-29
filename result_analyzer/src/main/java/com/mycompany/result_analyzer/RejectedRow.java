/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.mycompany.result_analyzer;

/**
 * One import row that was refused, with the reason.
 *
 * @param lineNumber the 1-based line in the input
 * @param content the original line text
 * @param reason why it was rejected
 */
public record RejectedRow(int lineNumber, String content, String reason) {}
