package com.wordscramble.game.service;

import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Deadline-based multithreaded countdown timer built on {@link ScheduledExecutorService}.
 *
 * <p>Key concurrency &amp; accuracy guarantees:
 * <ul>
 *   <li><b>No timer drift:</b> Calculates remaining time from a monotonic
 *       {@link System#nanoTime()} deadline rather than counting ticks.</li>
 *   <li><b>No duplicate tasks:</b> Starting or resuming always cancels any
 *       previous {@link ScheduledFuture} and bumps a {@code generation} counter
 *       so stale ticks self-terminate immediately.</li>
 *   <li><b>Idempotent timeout:</b> {@link TimerListener#onTimeout()} is guarded
 *       by an {@link AtomicBoolean} and invoked at most once per round.</li>
 *   <li><b>Swing-independent:</b> Notifies {@link TimerListener} from the timer
 *       thread; UI consumers must marshal updates onto the EDT via
 *       {@code SwingUtilities.invokeLater}.</li>
 * </ul>
 */
public class TimerService {

    /**
     * Callback contract for receiving countdown ticks and timeout notifications.
     */
    public interface TimerListener {
        /**
         * Called periodically while the countdown is active.
         *
         * @param remainingSeconds    ceiling whole seconds remaining
         * @param remainingMillis     exact milliseconds remaining
         * @param totalDurationMillis original round duration in milliseconds
         */
        void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis);

        /**
         * Called once when the countdown reaches zero.
         */
        void onTimeout();
    }

    private static final long DEFAULT_TICK_INTERVAL_MILLIS = 50L;

    private final ScheduledExecutorService scheduler;
    private final long tickIntervalMillis;

    private ScheduledFuture<?> activeTask;
    private TimerListener listener;
    private long generation = 0L;
    private long totalDurationNanos = 0L;
    private long deadlineNanos = 0L;
    private long pausedRemainingNanos = 0L;
    private boolean running = false;
    private boolean paused = false;
    private boolean shutdown = false;
    private AtomicBoolean timeoutFired = new AtomicBoolean(false);

    /**
     * Creates a {@code TimerService} with a default 50 ms UI-friendly tick interval.
     */
    public TimerService() {
        this(DEFAULT_TICK_INTERVAL_MILLIS);
    }

    /**
     * Creates a {@code TimerService} with a custom tick interval (useful for fast unit tests).
     *
     * @param tickIntervalMillis tick cadence in milliseconds (must be positive)
     */
    public TimerService(long tickIntervalMillis) {
        if (tickIntervalMillis <= 0) {
            throw new IllegalArgumentException("Tick interval must be positive.");
        }
        this.tickIntervalMillis = tickIntervalMillis;
        this.scheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "tangle-timer-thread");
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * Starts (or restarts) a countdown for the given number of seconds.
     * Any previously running or paused task is cancelled first.
     *
     * @param durationSeconds round duration in seconds (must be positive)
     * @param listener        callback target (non-null)
     */
    public void start(int durationSeconds, TimerListener listener) {
        if (durationSeconds <= 0) {
            throw new IllegalArgumentException("Duration seconds must be positive.");
        }
        startMillis(TimeUnit.SECONDS.toMillis(durationSeconds), listener);
    }

    /**
     * Starts (or restarts) a countdown using milliseconds (helpful for sub-second tests).
     *
     * @param durationMillis round duration in milliseconds (must be positive)
     * @param listener       callback target (non-null)
     */
    public synchronized void startMillis(long durationMillis, TimerListener listener) {
        if (shutdown) {
            throw new IllegalStateException("TimerService has already been shut down.");
        }
        if (durationMillis <= 0) {
            throw new IllegalArgumentException("Duration millis must be positive.");
        }
        Objects.requireNonNull(listener, "TimerListener must not be null.");

        cancelActiveTaskInternal();

        this.generation++;
        this.listener = listener;
        this.totalDurationNanos = TimeUnit.MILLISECONDS.toNanos(durationMillis);
        this.deadlineNanos = System.nanoTime() + this.totalDurationNanos;
        this.pausedRemainingNanos = this.totalDurationNanos;
        this.running = true;
        this.paused = false;
        this.timeoutFired = new AtomicBoolean(false);

        scheduleTickTask(this.generation);
    }

    /**
     * Pauses the active countdown and preserves remaining nanoseconds.
     */
    public synchronized void pause() {
        if (!running || paused || shutdown) {
            return;
        }
        long remaining = Math.max(0L, deadlineNanos - System.nanoTime());
        cancelActiveTaskInternal();
        this.generation++;
        this.pausedRemainingNanos = remaining;
        this.running = false;
        this.paused = true;
    }

    /**
     * Resumes a previously paused countdown from its saved remaining time.
     */
    public synchronized void resume() {
        if (!paused || shutdown || listener == null) {
            return;
        }
        if (pausedRemainingNanos <= 0L) {
            this.paused = false;
            this.running = false;
            if (timeoutFired.compareAndSet(false, true)) {
                TimerListener target = this.listener;
                scheduler.execute(() -> {
                    target.onTick(0, 0L, TimeUnit.NANOSECONDS.toMillis(totalDurationNanos));
                    target.onTimeout();
                });
            }
            return;
        }

        this.generation++;
        this.deadlineNanos = System.nanoTime() + this.pausedRemainingNanos;
        this.paused = false;
        this.running = true;
        scheduleTickTask(this.generation);
    }

    /**
     * Stops and cancels the current timer without shutting down the executor,
     * allowing future rounds or restarted games to reuse this service.
     */
    public synchronized void stop() {
        cancelActiveTaskInternal();
        this.generation++;
        this.running = false;
        this.paused = false;
        this.pausedRemainingNanos = 0L;
    }

    /**
     * Permanently shuts down the underlying {@link ScheduledExecutorService}.
     * Should be called when the application exits.
     */
    public synchronized void shutdown() {
        if (shutdown) {
            return;
        }
        stop();
        this.shutdown = true;
        this.scheduler.shutdownNow();
    }

    public synchronized boolean isRunning() {
        return running;
    }

    public synchronized boolean isPaused() {
        return paused;
    }

    public synchronized boolean isShutdown() {
        return shutdown;
    }

    /**
     * Returns the current remaining seconds (ceiling-rounded) in a thread-safe way.
     */
    public synchronized int getRemainingSeconds() {
        long millis = getRemainingMillis();
        return (int) ((millis + 999L) / 1000L);
    }

    /**
     * Returns the current remaining milliseconds in a thread-safe way.
     */
    public synchronized long getRemainingMillis() {
        long remainingNanos;
        if (running) {
            remainingNanos = Math.max(0L, deadlineNanos - System.nanoTime());
        } else if (paused) {
            remainingNanos = Math.max(0L, pausedRemainingNanos);
        } else {
            remainingNanos = 0L;
        }
        return TimeUnit.NANOSECONDS.toMillis(remainingNanos);
    }

    /**
     * Returns elapsed milliseconds for the current round, useful for response-time stats.
     */
    public synchronized long getElapsedMillis() {
        if (totalDurationNanos <= 0L) {
            return 0L;
        }
        long remainingNanos = TimeUnit.MILLISECONDS.toNanos(getRemainingMillis());
        long elapsedNanos = Math.max(0L, totalDurationNanos - remainingNanos);
        return TimeUnit.NANOSECONDS.toMillis(elapsedNanos);
    }

    private void scheduleTickTask(long taskGeneration) {
        this.activeTask = scheduler.scheduleAtFixedRate(
                () -> handleTick(taskGeneration),
                0L,
                tickIntervalMillis,
                TimeUnit.MILLISECONDS
        );
    }

    private void handleTick(long taskGeneration) {
        final TimerListener target;
        final long remainingMillis;
        final long totalMillis;
        final int remainingSeconds;
        final AtomicBoolean roundTimeoutGuard;
        final boolean timedOutNow;

        synchronized (this) {
            // Ignore ticks from cancelled, paused, or superseded timer generations
            if (shutdown || !running || paused || taskGeneration != this.generation) {
                return;
            }

            long remainingNanos = Math.max(0L, deadlineNanos - System.nanoTime());
            remainingMillis = TimeUnit.NANOSECONDS.toMillis(remainingNanos);
            totalMillis = TimeUnit.NANOSECONDS.toMillis(totalDurationNanos);
            remainingSeconds = (int) ((remainingMillis + 999L) / 1000L);
            target = this.listener;
            roundTimeoutGuard = this.timeoutFired;

            if (remainingNanos == 0L) {
                this.running = false;
                cancelActiveTaskInternal();
                timedOutNow = true;
            } else {
                timedOutNow = false;
            }
        }

        if (target == null) {
            return;
        }

        // Invoke listener callbacks OUTSIDE the synchronized lock to avoid deadlocks
        target.onTick(remainingSeconds, remainingMillis, totalMillis);

        if (timedOutNow && roundTimeoutGuard.compareAndSet(false, true)) {
            target.onTimeout();
        }
    }

    private void cancelActiveTaskInternal() {
        if (activeTask != null) {
            activeTask.cancel(false);
            activeTask = null;
        }
    }
}
