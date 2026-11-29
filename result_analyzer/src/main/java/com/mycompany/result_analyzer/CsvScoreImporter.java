/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.result_analyzer;

import java.io.IOException;
import java.io.Reader;

/**
 * Imports scores from simple CSV text: {@code learner_id,assessment_id,score}. An empty score or
 * the word MISSING marks the result as missing (so "0" and "" mean different things).
 *
 * <p>Contract: each row is validated and applied independently. A bad row is recorded in the
 * {@link ImportResult} with its line number and reason and never touches the Gradebook; good rows
 * are kept. Every rejected row is reported, not just the first. A second row for the same learner
 * and assessment is rejected (the first one wins), so one import cannot silently overwrite itself.
 * Learners must already exist, so a typo in an id cannot create a phantom learner.
 *
 * <p>Limitation: no quoted fields. Ids cannot contain commas anyway (see {@link Ids}).
 *
 * <p>Design note: a Factory was considered and not used. One row creates one Score; no family of
 * related value objects is built, so a factory would add a class without removing any variation.
 * @author Koosha Shamdani
 */
public final class CsvScoreImporter {
    
     private CsvScoreImporter() {}
     
     /**
     * Imports from text already in memory.
     *
     * @param gradebook the Gradebook to update
     * @param csv the CSV text
     * @return what was accepted and rejected
     */
    public static ImportResult importText(Gradebook gradebook, String csv) {
    
        return null; 
    }
    
     /**
     * Imports from a reader. The caller owns and closes the reader.
     *
     * @param gradebook the Gradebook to update
     * @param reader the source of CSV lines
     * @return what was accepted and rejected
     * @throws IOException if reading fails (rows already applied stay applied)
     */
    public static ImportResult importFrom(Gradebook gradebook, Reader reader) throws IOException {
        return null; 
    }
    
}
