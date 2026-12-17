package dk.willnoes.riftscout.riot;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.LongSupplier;

/**
 * Sliding-window limiter for several windows at once, e.g. 20 per second AND 100 per two minutes.
 * acquire() blocks until a request is allowed in every window. Thread safe.
 */
public class RateLimiter {

    public interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private final int[] limits;
    private final long[] windowsMs;
    private final Deque<Long>[] sent;
    private final LongSupplier clock;
    private final Sleeper sleeper;

    public RateLimiter(int[] limits, long[] windowsMs) {
        this(limits, windowsMs, System::currentTimeMillis, Thread::sleep);
    }

    @SuppressWarnings("unchecked")
    public RateLimiter(int[] limits, long[] windowsMs, LongSupplier clock, Sleeper sleeper) {
        if (limits.length != windowsMs.length) throw new IllegalArgumentException("limits and windows differ in length");
        this.limits = limits.clone();
        this.windowsMs = windowsMs.clone();
        this.sent = new Deque[limits.length];
        for (int i = 0; i < limits.length; i++) sent[i] = new ArrayDeque<>();
        this.clock = clock;
        this.sleeper = sleeper;
    }

    public synchronized void acquire() throws InterruptedException {
        while (true) {
            long now = clock.getAsLong();
            long wait = 0;
            for (int i = 0; i < limits.length; i++) {
                Deque<Long> q = sent[i];
                while (!q.isEmpty() && q.peekFirst() <= now - windowsMs[i]) q.pollFirst();
                if (q.size() >= limits[i]) {
                    wait = Math.max(wait, q.peekFirst() + windowsMs[i] - now + 1);
                }
            }
            if (wait <= 0) {
                for (Deque<Long> q : sent) q.addLast(now);
                return;
            }
            sleeper.sleep(wait);
        }
    }

    /** Called after a 429: stop everyone for the given time. */
    public synchronized void backOff(long millis) throws InterruptedException {
        sleeper.sleep(millis);
    }
}
