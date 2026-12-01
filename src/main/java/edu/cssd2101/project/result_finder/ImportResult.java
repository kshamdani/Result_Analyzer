package edu.cssd2101.project.result_finder;

import java.util.List;

/**
 * The outcome of one import: how many rows were applied and every row that was not.
 *
 * @param accepted number of rows applied to the Gradebook
 * @param rejected every rejected row, in input order
 * @author Koosha Shamdani
 */
public record ImportResult(int accepted, List<RejectedRow> rejected) {

    /** Makes the rejected list unmodifiable. */
    public ImportResult {
        rejected = List.copyOf(rejected);
    }

    /**
     * Tells whether every row was accepted.
     *
     * @return true if nothing was rejected
     */
    public boolean isClean() {
        return rejected.isEmpty();
    }
}
