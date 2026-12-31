package com.aricneto.twistytimer.utils;

import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.PictureDrawable;
import java.util.HashMap;
import java.util.Map;
import org.worldcubeassociation.tnoodle.svglite.Color;

import com.aricneto.twistytimer.puzzle.NbyNCubePuzzle;
import com.aricneto.twistytimer.puzzle.PracticeEvents;
import com.caverock.androidsvg.SVG;
import com.caverock.androidsvg.SVGParseException;

import org.worldcubeassociation.tnoodle.scrambles.InvalidScrambleException;
import org.worldcubeassociation.tnoodle.scrambles.Puzzle;

import org.worldcubeassociation.tnoodle.puzzle.ClockPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.FaceTurningOctahedronPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.FourByFourCubePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.MegaminxPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.NoInspectionFiveByFiveCubePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.NoInspectionFourByFourCubePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.NoInspectionThreeByThreeCubePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.PyraminxPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.SkewbPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.SquareOnePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.ThreeByThreeCubePuzzle;
import org.worldcubeassociation.tnoodle.puzzle.ThreeByThreeCubeFewestMovesPuzzle;
import org.worldcubeassociation.tnoodle.puzzle.TwoByTwoCubePuzzle;

/**
 * Util for generating and drawing scrambles
 */
public class ScrambleGenerator {
    private Puzzle puzzle;
    private String puzzleType;

    public ScrambleGenerator(String type) {
        this(type, "");
    }

    public ScrambleGenerator(String type, String category) {
        puzzleType = PracticeEvents.cubeType(type, category);
        switch (type) {
            case PuzzleUtils.TYPE_333_FMC:
                puzzle = new ThreeByThreeCubeFewestMovesPuzzle();
                break;
            case PuzzleUtils.TYPE_333_BLD:
            case PuzzleUtils.TYPE_MULTI_BLD:
                puzzle = new NoInspectionThreeByThreeCubePuzzle();
                break;
            case PuzzleUtils.TYPE_444_BLD:
                puzzle = new NoInspectionFourByFourCubePuzzle();
                break;
            case PuzzleUtils.TYPE_555_BLD:
                puzzle = new NoInspectionFiveByFiveCubePuzzle();
                break;
            case PuzzleUtils.TYPE_ALGORITHM_PRACTICE:
                puzzle = PuzzleUtils.TYPE_222.equals(puzzleType)
                        ? new TwoByTwoCubePuzzle() : new ThreeByThreeCubePuzzle();
                break;
            case PuzzleUtils.TYPE_222:
                puzzle = new TwoByTwoCubePuzzle();
                break;
            case "OLL":
            case "PLL":
            case PuzzleUtils.TYPE_333_OH:
            case PuzzleUtils.TYPE_333:
                puzzle = new ThreeByThreeCubePuzzle();
                break;
            case PuzzleUtils.TYPE_444:
                puzzle = new FourByFourCubePuzzle();
                break;
            case PuzzleUtils.TYPE_555:
                puzzle = new NbyNCubePuzzle(5);
                break;
            case PuzzleUtils.TYPE_666:
                puzzle = new NbyNCubePuzzle(6);
                break;
            case PuzzleUtils.TYPE_777:
                puzzle = new NbyNCubePuzzle(7);
                break;
            case PuzzleUtils.TYPE_MEGA:
                puzzle = new MegaminxPuzzle();
                break;
            case PuzzleUtils.TYPE_PYRA:
                puzzle = new PyraminxPuzzle();
                break;
            case PuzzleUtils.TYPE_SKEWB:
                puzzle = new SkewbPuzzle();
                break;
            case PuzzleUtils.TYPE_FTO:
                puzzle = new FaceTurningOctahedronPuzzle();
                break;
            case PuzzleUtils.TYPE_CLOCK:
                puzzle = new ClockPuzzle();
                break;
            case PuzzleUtils.TYPE_SQUARE1:
                puzzle = new SquareOnePuzzle();
                break;
            default:
                puzzle = new ThreeByThreeCubePuzzle();
                break;
        }
    }

    public Puzzle getPuzzle() {
        return puzzle;
    }

    public void setPuzzle(Puzzle puzzle) {
        this.puzzle = puzzle;
    }

    /**
     * Returns a scramble drawable showing the puzzled scrambled
     * Uses Tnoodle lib
     *
     * @return
     */

    public Drawable generateImageFromScramble(SharedPreferences sp, String scramble) {
        // Getting the color scheme
        String top;
        String left;
        String front;
        String right;
        String back;
        String down;
        // Due to a bug in the TNoodle library, the default Skewb scheme has the faces in a different order,
        // so we must account for this by creating a special case with some default colors flipped
        if (! puzzleType.equals(PuzzleUtils.TYPE_SKEWB)) {
            top = sp.getString("cubeTop", "FFFFFF");
            left = sp.getString("cubeLeft", "FF8B24");
            front = sp.getString("cubeFront", "02D040");
            right = sp.getString("cubeRight", "EC0000");
            back = sp.getString("cubeBack", "304FFE");
            down = sp.getString("cubeDown", "FDD835");
        } else {
            top = sp.getString("cubeTop", "FFFFFF");
            left = sp.getString("cubeFront", "02D040");
            front = sp.getString("cubeRight", "EC0000");
            right = sp.getString("cubeBack", "304FFE");
            back = sp.getString("cubeLeft", "EF6C00");
            down = sp.getString("cubeDown", "FDD835");
        }

        String scheme = back + "," + down + "," + front + "," + left + "," + right + "," + top;
        if ("OLL".equals(puzzleType) || "PLL".equals(puzzleType)) {
            scheme = com.aricneto.twistytimer.puzzle.TrainingOrientation.read(sp)
                    .scheme(new String[]{top, right, front, down, left, back});
        }
        String cubeImg = null;
        Drawable pic = null;

        try {
            Map<String, Color> colors = PuzzleUtils.TYPE_FTO.equals(puzzleType)
                    ? puzzle.getDefaultColorScheme() : puzzle.parseColorScheme(scheme);
            if (sp.getBoolean("palette." + puzzleType, false)) {
                colors = new HashMap<>(colors);
                for (String face : puzzle.getDefaultColorScheme().keySet()) {
                    String hex = sp.getString("sticker." + puzzleType + "." + face, "");
                    if (hex.matches("[0-9a-fA-F]{6}")) {
                        int rgb = Integer.parseInt(hex, 16);
                        colors.put(face, new Color(rgb >> 16, (rgb >> 8) & 255, rgb & 255));
                    }
                }
            }
            cubeImg = puzzle.drawScramble(scramble, colors).toString();
        } catch (InvalidScrambleException e) {
            e.printStackTrace();
        }

        if (cubeImg != null) {
            try {
                pic = new PictureDrawable(SVG.getFromString(cubeImg).renderToPicture());
            } catch (SVGParseException e) {
                e.printStackTrace();
            }
        }

        return pic;
    }
}
