package com.aricneto.twistytimer.solver;

import com.aricneto.twistytimer.solver.RubiksCubeSolver.State;
import java.util.HashMap;
import java.util.Map;

/** IDA* for the left 1x2x3 block, with exact distances for its edges and corners. */
public final class BlockHint {
    private static final String[] MOVES = "U U2 U' D D2 D' R R2 R' L L2 L' F F2 F' B B2 B'".split(" ");
    private static final int[][] EDGE = transitions(false);
    private static final int[][] CORNER = transitions(true);
    private static final int GOAL_EDGES = 11 * 2 * 24 * 24 + 3 * 2 * 24;
    private static final int GOAL_CORNERS = 7 * 3 * 24 + 4 * 3;
    private static final int[] EDGE_DISTANCE = distances(EDGE, GOAL_EDGES, 24 * 24 * 24);
    private static final int[] CORNER_DISTANCE = distances(CORNER, GOAL_CORNERS, 24 * 24);

    private BlockHint() {}

    private static int[][] transitions(boolean corner) {
        int[][] table = new int[MOVES.length][24];
        int radix = corner ? 3 : 2;
        for (int m = 0; m < MOVES.length; m++) {
            State move = State.moves.get(MOVES[m]);
            byte[] permutation = corner ? move.cornersPermutation : move.edgesPermutation;
            byte[] twists = corner ? move.cornersOrientation : move.edgesOrientation;
            for (int i = 0; i < permutation.length; i++) {
                for (int twist = 0; twist < radix; twist++) {
                    table[m][permutation[i] * radix + twist] = i * radix + (twist + twists[i]) % radix;
                }
            }
        }
        return table;
    }

    private static int shift(int[] move, int state, boolean edges) {
        int pair = move[state / 24 % 24] * 24 + move[state % 24];
        return edges ? move[state / 576] * 576 + pair : pair;
    }

    private static int[] distances(int[][] table, int goal, int size) {
        int[] depths = new int[size];
        java.util.Arrays.fill(depths, -1);
        int[] queue = new int[size];
        queue[0] = goal;
        depths[goal] = 0;
        int tail = 1;
        for (int head = 0; head < tail; head++) {
            int state = queue[head];
            for (int[] move : table) {
                int next = shift(move, state, table == EDGE);
                if (depths[next] < 0) {
                    depths[next] = depths[state] + 1;
                    queue[tail++] = next;
                }
            }
        }
        return depths;
    }

    public static String solve(String scramble) {
        int edges = GOAL_EDGES;
        int corners = GOAL_CORNERS;
        for (String move : scramble.trim().split("\\s+")) {
            int index = java.util.Arrays.asList(MOVES).indexOf(move);
            if (index < 0) return "";
            edges = shift(EDGE[index], edges, true);
            corners = shift(CORNER[index], corners, false);
        }
        String[] path = new String[12];
        for (int depth = 0; depth <= path.length; depth++) {
            if (search(edges, corners, -1, 0, depth, path))
                return String.join(" ", java.util.Arrays.copyOf(path, depth));
        }
        return "";
    }

    private static boolean search(int edges, int corners, int previous, int level, int left, String[] path) {
        if (EDGE_DISTANCE[edges] > left || CORNER_DISTANCE[corners] > left
                || Thread.currentThread().isInterrupted()) return false;
        if (left == 0) return edges == GOAL_EDGES && corners == GOAL_CORNERS;
        for (int i = 0; i < MOVES.length; i++) {
            int face = i / 3;
            if (face == previous || (face % 2 == 0 && previous == face + 1)) continue;
            path[level] = MOVES[i];
            if (search(shift(EDGE[i], edges, true), shift(CORNER[i], corners, false),
                    face, level + 1, left - 1, path)) return true;
        }
        return false;
    }
}
