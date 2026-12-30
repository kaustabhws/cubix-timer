package com.aricneto.twistytimer.puzzle;

import android.os.Process;
import android.util.Log;
import com.aricneto.twistytimer.utils.Prefs;
import org.worldcubeassociation.tnoodle.puzzle.FaceTurningOctahedronPuzzle;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** One solver thread keeps TNoodle's thread-local searcher warm. A small queue of pending
 * scrambles survives process death, so opening FTO need not wait for table creation. */
public final class FtoScrambles {
    private static final String PENDING = "fto.pending.0.20.2";
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(r ->
            new Thread(() -> {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
                r.run();
            }, "fto-solver"));
    private static final int CAPACITY = 3;
    private static final java.util.ArrayDeque<Integer> order = new java.util.ArrayDeque<>();
    private static final java.util.Map<Integer, Future<String>> pending = new java.util.HashMap<>();
    private static FaceTurningOctahedronPuzzle puzzle;

    private FtoScrambles() {}

    public static synchronized void prepare() {
        if (!order.isEmpty()) return;
        for (int slot = 0; slot < CAPACITY; slot++) {
            if (Prefs.getPrefs().contains(PENDING + slot)) enqueue(slot);
        }
        for (int slot = 0; slot < CAPACITY; slot++) {
            if (!pending.containsKey(slot)) enqueue(slot);
        }
    }

    private static void enqueue(int slot) {
        order.addLast(slot);
        pending.put(slot, worker.submit(() -> {
            String saved = Prefs.getPrefs().getString(PENDING + slot, null);
            if (saved != null && !saved.isEmpty()) return saved;
            if (puzzle == null) puzzle = new FaceTurningOctahedronPuzzle();
            String moves = puzzle.generateScramble();
            if (!Prefs.getPrefs().edit().putString(PENDING + slot, moves).commit())
                Log.w("FTO", "Could not save pending scramble");
            return moves;
        }));
    }

    // Only called by scramble generation workers. Cancelling a request does not
    // cancel the shared solver initialization. Clear the slot before returning it.
    public static synchronized String next() throws InterruptedException, ExecutionException {
        prepare();
        int slot = order.getFirst();
        String moves;
        try {
            moves = pending.get(slot).get();
        } catch (ExecutionException failed) {
            order.removeFirst();
            enqueue(slot);
            throw failed;
        }
        // The cached result precedes the next background refill even on a cold process.
        if (!Prefs.getPrefs().edit().remove(PENDING + slot).commit())
            Log.w("FTO", "Could not clear consumed scramble");
        order.removeFirst();
        enqueue(slot);
        return moves;
    }
}
