package com.aricneto.twistytimer.stats;

import android.graphics.Canvas;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import com.github.mikephil.charting.renderer.LineChartRenderer;
import java.util.ArrayList;
import java.util.WeakHashMap;

/** Reduce overdraw only at overview scales. The chart keeps every original solve for zoom and stats. */
public final class HistoryRenderer extends LineChartRenderer {
    private final LineChart graph;
    private final WeakHashMap<LineDataSet<?>, Preview> previews = new WeakHashMap<>();

    public HistoryRenderer(LineChart graph) {
        super(graph, graph.getAnimator(), graph.getViewPortHandler());
        this.graph = graph;
    }

    @Override
    protected void drawDataSet(Canvas canvas, ILineDataSet<?> series) {
        if (!(series instanceof LineDataSet<?> line) || line.getEntryCount() < 2000) {
            super.drawDataSet(canvas, series);
            return;
        }
        int size = line.getEntryCount();
        float width = Math.max(1, graph.getWidth() * graph.getScaleX());
        int step = Integer.highestOneBit((int) (size / width));
        Preview preview = previews.get(line);
        if (step < 4) {
            if (preview != null) line.setDrawCirclesEnabled(preview.circles);
            super.drawDataSet(canvas, series);
            return;
        }
        if (preview == null || preview.step != step || preview.size != size) {
            boolean circles = preview == null ? line.isDrawCirclesEnabled() : preview.circles;
            preview = new Preview(line, step, circles);
            previews.put(line, preview);
        }
        line.setDrawCirclesEnabled(false);
        super.drawDataSet(canvas, preview.reduced);
    }

    private static final class Preview {
        final int step;
        final int size;
        final boolean circles;
        final LineDataSet<Object> reduced;

        Preview(LineDataSet<?> source, int step, boolean circles) {
            this.step = step;
            this.size = source.getEntryCount();
            this.circles = circles;
            // Preserve peaks and troughs in chronological order, including both endpoints.
            var points = new ArrayList<Entry<Object>>();
            points.add(point(source, 0));
            for (int first = 1; first < size - 1; first += step) {
                int low = first;
                int high = first;
                int end = Math.min(size - 1, first + step);
                for (int i = first + 1; i < end; i++) {
                    float y = source.getEntryForIndex(i).getY();
                    if (y < source.getEntryForIndex(low).getY()) low = i;
                    if (y > source.getEntryForIndex(high).getY()) high = i;
                }
                points.add(point(source, Math.min(low, high)));
                if (low != high) points.add(point(source, Math.max(low, high)));
            }
            points.add(point(source, size - 1));
            reduced = new LineDataSet<>(points, source.getLabel());
            reduced.setColor(source.getColor());
            reduced.setLineWidth(source.getLineWidth() / android.content.res.Resources.getSystem().getDisplayMetrics().density);
            reduced.setDrawCirclesEnabled(false);
            reduced.setDrawValuesEnabled(false);
        }

        private static Entry<Object> point(LineDataSet<?> line, int index) {
            var entry = line.getEntryForIndex(index);
            return new Entry<>(entry.getX(), entry.getY(), null, null);
        }
    }
}
