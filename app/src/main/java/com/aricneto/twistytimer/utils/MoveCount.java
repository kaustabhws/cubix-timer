package com.aricneto.twistytimer.utils;

import java.text.NumberFormat;

/** FMC uses the existing solve value and averages with 1,000 stored units per move. */
public final class MoveCount {
    private MoveCount() {}

    public static int parse(String input) {
        int count = Integer.parseInt(input.trim());
        if (count < 1 || count > Integer.MAX_VALUE / 1000) throw new NumberFormatException(input);
        return count * 1000;
    }

    public static String format(double moves) {
        NumberFormat format = NumberFormat.getNumberInstance();
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(2);
        return format.format(moves);
    }
}
