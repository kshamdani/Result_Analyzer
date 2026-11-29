/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Imports scores from simple CSV text: {@code learner_id,assessment_id,score}. An empty score or
 * the word MISSING marks the result as missing (so "0" and "" mean different things).
 *
 * Contract: each row is validated and applied independently. A bad row is recorded in the
 * {@link ImportResult} with its line number and reason and never touches the Gradebook; good rows
 * are kept. Every rejected row is reported, not just the first. A second row for the same learner
 * and assessment is rejected (the first one wins), so one import cannot silently overwrite itself.
 * Learners must already exist, so a typo in an id cannot create a phantom learner.
 *
 * Limitation: no quoted fields. Ids cannot contain commas anyway (see {@link Ids}).
 *
 * Design note: a Factory was considered and not used. One row creates one Score; no family of
 * related value objects is built, so a factory would add a class without removing any variation.
 * @author Koosha Shamdani
 */
public final class CsvScoreImporter {
    
public static ImportResult importFrom(Gradebook gradebook, Reader reader) throws IOException {
        BufferedReader lines = new BufferedReader(reader);
        List<RejectedRow> rejected = new ArrayList<>();
        Map<String, Integer> firstSeen = new HashMap<>();
        int accepted = 0;
        int lineNumber = 0;
        String line;
        while ((line = lines.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            if (lineNumber == 1 && line.strip().equalsIgnoreCase("learner_id,assessment_id,score")) {
                continue;
            }
            try {
                apply(gradebook, line, lineNumber, firstSeen);
                accepted++;
            } catch (IllegalArgumentException e) {
                rejected.add(new RejectedRow(lineNumber, line, e.getMessage()));
            }
        }
        return new ImportResult(accepted, rejected);
    }

    private static void apply(
            Gradebook gradebook, String line, int lineNumber, Map<String, Integer> firstSeen) {
        String[] parts = line.split(",", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("Expected 3 columns but found " + parts.length);
        }
        String learnerId = parts[0].strip();
        String assessmentId = parts[1].strip();
        String text = parts[2].strip();

        String key = learnerId + "|" + assessmentId;
        Integer earlier = firstSeen.get(key);
        if (earlier != null) {
            throw new IllegalArgumentException(
                    "Duplicate row for " + learnerId + "/" + assessmentId + " (first on line "
                            + earlier + ")");
        }
        if (text.isEmpty() || text.toUpperCase(Locale.ROOT).equals("MISSING")) {
            gradebook.markMissing(learnerId, assessmentId);
        } else {
            BigDecimal points;
            try {
                points = new BigDecimal(text);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Score is not a number: \"" + text + "\"");
            }
            gradebook.recordScore(learnerId, assessmentId, points);
        }
        // Only reached if the Gradebook accepted the row
        firstSeen.put(key, lineNumber);
    }
    
}
