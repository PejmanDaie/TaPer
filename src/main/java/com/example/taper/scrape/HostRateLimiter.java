package com.example.taper.scrape;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.LongSupplier;

/**
 * Serialises requests per host with a minimum gap between them, while leaving different hosts
 * free to run in parallel.
 * <p>
 * The gate is a {@link ReentrantLock} rather than a {@code synchronized} block on purpose: this
 * lock is held across a sleep, and on Java 21 a virtual thread blocked inside {@code synchronized}
 * pins its carrier thread — which would cap real parallelism at the size of the carrier pool and
 * undo the reason for using virtual threads at all. {@code ReentrantLock} and
 * {@code Thread.sleep} both unmount the virtual thread instead.
 */
@Component
public class HostRateLimiter {

    private static final Logger log = LoggerFactory.getLogger(HostRateLimiter.class);

    /** Seam for tests: lets them assert on the delay without actually waiting for it. */
    public interface Sleeper {

        void sleep(long millis) throws InterruptedException;

    }

    private final Map<String, Gate> gates = new ConcurrentHashMap<>();
    private final LongSupplier nanoTime;
    private final Sleeper sleeper;

    public HostRateLimiter() {
        this(System::nanoTime, Thread::sleep);
    }

    HostRateLimiter(LongSupplier nanoTime, Sleeper sleeper) {
        this.nanoTime = nanoTime;
        this.sleeper = sleeper;
    }

    /**
     * Blocks until this host may be contacted again. Interruption is not an error here: the flag
     * is restored and the caller proceeds to its request, which will fail fast on its own.
     */
    public void acquire(String url, long minDelayMillis) {
        if (minDelayMillis <= 0) {
            return;
        }
        Gate gate = gates.computeIfAbsent(hostOf(url), host -> new Gate());
        gate.lock.lock();
        try {
            long waitMillis = gate.waitMillis(nanoTime.getAsLong(), minDelayMillis);
            if (waitMillis > 0) {
                log.trace("Waiting {}ms before the next request to {}", waitMillis, hostOf(url));
                sleeper.sleep(waitMillis);
            }
            gate.lastRequestNanos = nanoTime.getAsLong();
        }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        finally {
            gate.lock.unlock();
        }
    }

    static String hostOf(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? url : host.toLowerCase();
        }
        catch (IllegalArgumentException ex) {
            return url;
        }
    }

    private static final class Gate {

        private final ReentrantLock lock = new ReentrantLock(true);

        private Long lastRequestNanos;

        long waitMillis(long now, long minDelayMillis) {
            if (lastRequestNanos == null) {
                return 0;
            }
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(now - lastRequestNanos);
            return Math.max(0, minDelayMillis - elapsedMillis);
        }
    }
}
