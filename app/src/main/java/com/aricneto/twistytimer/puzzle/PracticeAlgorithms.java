package com.aricneto.twistytimer.puzzle;

import com.aricneto.twistytimer.utils.PracticeMenu;

import android.content.Context;
import com.aricneto.twistify.R;
import com.aricneto.twistytimer.listener.DialogListenerMessage;
import com.aricneto.twistytimer.solver.RubiksCubeSolver.State;
import com.aricneto.twistytimer.utils.Prefs;
import com.aricneto.twistytimer.utils.PuzzleUtils;
import com.aricneto.twistytimer.utils.ThemeUtils;
import com.aricneto.twistytimer.utils.TimerDialog;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class PracticeAlgorithms {
    private PracticeAlgorithms() {}

    private static final String[] SETS = {"F2L", "CMLL", "2x2 OLL", "2x2 PBL", "3x3 triggers", "My algorithms"};
    private static final String[] TOP = {"", "U", "U2", "U'"};
    private static final Random random = new Random();
    private static final Map<String, List<String>> library = new LinkedHashMap<>();

    public static String inverse(String moves) {
        StringBuilder result = new StringBuilder();
        for (String move : moves.trim().split("\\s+")) {
            if (move.isEmpty()) continue;
            String undo = move.endsWith("2") ? move : move.endsWith("'")
                    ? move.substring(0, move.length() - 1) : move + "'";
            result.insert(0, undo + " ");
        }
        return result.toString().trim();
    }

    private static int locate(byte[] permutation, byte[] orientation, int piece) {
        for (int i = 0; i < permutation.length; i++)
            if (permutation[i] == piece) return i * 3 + orientation[i];
        throw new IllegalArgumentException();
    }

    // Encode exactly the FR pair, or the four upper corners modulo initial and final U turns.
    private static int key(State state, boolean pair) {
        if (pair) {
            int corner = locate(state.cornersPermutation, state.cornersOrientation, 6);
            int edge = locate(state.edgesPermutation, state.edgesOrientation, 2);
            // Treat U adjustments as one case. Only the relative offset matters if both are up.
            if (corner < 12 && edge >= 12 && edge < 24) {
                edge = 12 + (edge - 12 - (corner / 3) * 3 + 12) % 12;
            } else if (edge >= 12 && edge < 24) {
                edge = 12 + edge % 3;
            }
            if (corner < 12) corner %= 3;
            return 64 * corner + edge;
        }
        int minimum = Integer.MAX_VALUE;
        for (int offset = 0; offset < 4; offset++) {
            int code = 0;
            for (int i = 0; i < 4; i++) {
                int p = (i + offset) % 4;
                int label = (state.cornersPermutation[p] - state.cornersPermutation[offset] + 4) % 4;
                code = code * 12 + label * 3 + state.cornersOrientation[p];
            }
            minimum = Math.min(code, minimum);
        }
        return minimum;
    }

    public static List<String> generate(boolean pair) {
        // Every trigger preserves the other three slots and cross. Sune and T-perm
        // generate last-layer corners while preserving the two Roux blocks.
        String[] generators = pair
                ? new String[]{"R U R'", "R U' R'", "R U2 R'", "F' U F", "F' U' F", "F' U2 F"}
                : new String[]{"R U R' U R U2 R'", "R U2 R' U' R U' R'",
                        "R U R' U' R' F R2 U' R' U' R U R' F'"};
        Map<Integer, String> found = new LinkedHashMap<>();
        List<String> queue = new ArrayList<>();
        found.put(key(State.id, pair), "");
        queue.add("");
        for (int i = 0; i < queue.size(); i++) {
            for (String adjustment : TOP) {
                for (String generator : generators) {
                    String setup = (queue.get(i) + " " + adjustment + " " + generator).trim().replace("  ", " ");
                    State state = State.id.applySequence(setup.split(" "));
                    int code = key(state, pair);
                    if (!found.containsKey(code)) {
                        found.put(code, inverse(setup));
                        queue.add(setup);
                    }
                }
            }
        }
        found.remove(key(State.id, pair));
        return new ArrayList<>(found.values());
    }

    public static synchronized List<String> cases(String set) {
        if (set.equals("My algorithms")) return new ArrayList<>();
        return library.computeIfAbsent(set, name -> {
            switch (name) {
                case "F2L": return generate(true);
                case "CMLL": return generate(false);
                case "2x2 OLL": return java.util.Arrays.asList("R U R' U R U2 R'", "R U2 R' U' R U' R'",
                        "R2 U2 R U2 R2", "F R U R' U' F'", "R U R' U' R' F R F'",
                        "F R' F' R U R U' R'", "R U2 R2 U' R2 U' R2 U2 R");
                case "2x2 PBL": return java.util.Arrays.asList("R2 F2 R2", "R2 U' R2 U2 F2 U' R2",
                        "R U' R F2 R' U R'", "R U' R' U' F2 U' R U R' U F2",
                        "R2 U' B2 U2 R2 U' R2");
                default: return java.util.Arrays.asList("R U R' U'", "L' U' L U", "R' F R F'");
            }
        });
    }

    public static List<String> active(String set) {
        List<String> selected = new ArrayList<>();
        for (String line : Prefs.getPrefs().getString("algs." + set, String.join("\n", cases(set))).split("\n"))
            if (!line.trim().isEmpty()) selected.add(line.trim());
        return selected;
    }

    public static void pick(Context context, DialogListenerMessage listener) {
        new PracticeMenu(context).setTitle(R.string.practice_algorithms).setItems(SETS, (d, index) -> {
            String set = SETS[index];
            TimerDialog dialog = ThemeUtils.roundDialog(context, new TimerDialog(context)
                    .title(R.string.practice_algorithms)
                    .input(context.getString(R.string.practice_algorithm_input), String.join("\n", active(set)), false, (picker, input) -> {
                        for (String line : input.toString().split("\n")) {
                            if (!line.trim().matches("(?:[URFDLB][2']? +)*[URFDLB][2']?")) {
                                android.widget.Toast.makeText(context, "Use space-separated face turns", android.widget.Toast.LENGTH_SHORT).show();
                                return;
                            }
                        }
                        Prefs.getPrefs().edit().putString("algs." + set, input.toString()).apply();
                        PracticeEvents.select(context, listener, PuzzleUtils.TYPE_ALGORITHM_PRACTICE, "Practice / " + set);
                    }).positiveText(R.string.action_done).negativeText(R.string.action_cancel));
            dialog.getInputEditText().setSingleLine(false);
            dialog.getInputEditText().setLines(8);
            dialog.show();
        }).show();
    }

    public static String[] scramble(String category) {
        if (!category.startsWith("Practice / ")) return null;
        String set = category.substring("Practice / ".length());
        if (!java.util.Arrays.asList(SETS).contains(set)) return null;
        var options = active(set);
        if (options.isEmpty()) return null;
        int index = random.nextInt(options.size());
        String moves = options.get(index);
        return new String[]{(index + 1) + ": " + moves, inverse(moves)};
    }
}
