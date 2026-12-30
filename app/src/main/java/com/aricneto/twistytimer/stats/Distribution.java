package com.aricneto.twistytimer.stats;

import java.util.TreeMap;

/** Running order statistics. DNFs occupy the highest ranks in a trimmed average. */
public final class Distribution {
    private final TreeMap<Long, Integer> counts = new TreeMap<>();
    private int total;
    private int valid;
    private long sum;

    public void add(long value) {
        total++;
        if (value == AverageCalculator.DNF) return;
        counts.merge(value, 1, Integer::sum);
        valid++;
        sum += value;
    }

    private long rank(int index) {
        for (var entry : counts.entrySet()) {
            index -= entry.getValue();
            if (index < 0) return entry.getKey();
        }
        return AverageCalculator.UNKNOWN;
    }

    public long median() {
        if (valid == 0) return AverageCalculator.UNKNOWN;
        return (rank((valid - 1) / 2) + rank(valid / 2)) / 2;
    }

    public long trimmed(int percent) {
        if (total < 3) return AverageCalculator.UNKNOWN;
        int trim = (int) Math.ceil(total * percent / 100.0);
        if (trim * 2 >= total) return AverageCalculator.UNKNOWN;
        if (total - valid > trim) return AverageCalculator.DNF;
        long result = sum;
        int start = 0;
        for (var entry : counts.entrySet()) {
            int end = start + entry.getValue();
            int excluded = Math.max(0, Math.min(trim, end) - start)
                    + Math.max(0, end - Math.max(start, total - trim));
            result -= entry.getKey() * excluded;
            start = end;
        }
        return result / (total - 2 * trim);
    }
}
