package com.aricneto.twistytimer.utils;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BackupPuzzleTest {
    @Test
    public void onlySelectablePuzzleIdsAreAccepted() {
        for (int index = 0; index < 12; index++) {
            assertTrue(PuzzleUtils.isSupportedPuzzle(PuzzleUtils.getPuzzleInPosition(index)));
        }
        assertFalse(PuzzleUtils.isSupportedPuzzle("3x3"));
        assertFalse(PuzzleUtils.isSupportedPuzzle(""));
        assertFalse(PuzzleUtils.isSupportedPuzzle(null));
    }
}
