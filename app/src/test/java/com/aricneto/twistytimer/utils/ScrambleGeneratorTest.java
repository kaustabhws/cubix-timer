package com.aricneto.twistytimer.utils;

import org.junit.Test;
import org.worldcubeassociation.tnoodle.scrambles.Puzzle;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ScrambleGeneratorTest {
    @Test
    public void supportedPuzzlesGenerateDrawableScrambles() throws Exception {
        String[] types = {
                PuzzleUtils.TYPE_222, PuzzleUtils.TYPE_333, PuzzleUtils.TYPE_444,
                PuzzleUtils.TYPE_555, PuzzleUtils.TYPE_666, PuzzleUtils.TYPE_777,
                PuzzleUtils.TYPE_MEGA, PuzzleUtils.TYPE_PYRA, PuzzleUtils.TYPE_SKEWB,
                PuzzleUtils.TYPE_CLOCK, PuzzleUtils.TYPE_SQUARE1, PuzzleUtils.TYPE_FTO
        };
        for (String type : types) {
            Puzzle puzzle = new ScrambleGenerator(type).getPuzzle();
            if (PuzzleUtils.TYPE_FTO.equals(type)) {
                assertTrue(puzzle instanceof org.worldcubeassociation.tnoodle.puzzle.FaceTurningOctahedronPuzzle);
            }
            String scramble = puzzle.generateScramble();
            assertFalse(type, scramble.trim().isEmpty());
            String diagram = puzzle.drawScramble(scramble, null).toString();
            assertTrue(type, diagram.contains("<svg"));
        }
    }
}
