package dk.willnoes.riftscout.riot;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterTest {

    @Test
    void waitsWhenEitherWindowIsFull() throws InterruptedException {
        AtomicLong now = new AtomicLong(0);
        AtomicLong slept = new AtomicLong(0);
        RateLimiter limiter = new RateLimiter(new int[]{2, 3}, new long[]{1_000, 10_000}, now::get, ms -> {
            slept.addAndGet(ms);
            now.addAndGet(ms);
        });

        limiter.acquire();
        limiter.acquire();
        assertEquals(0, slept.get());

        limiter.acquire(); // short window full -> waits ~1 s
        assertTrue(now.get() >= 1_000 && now.get() < 1_100, "now=" + now.get());

        limiter.acquire(); // long window (3 per 10 s) full -> waits until 10 s after the first call
        assertTrue(now.get() >= 10_000 && now.get() < 10_100, "now=" + now.get());
    }
}
