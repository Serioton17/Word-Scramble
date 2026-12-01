package com.wordscramble.game;

import com.wordscramble.game.service.TimerService;
import com.wordscramble.game.service.TimerService.TimerListener;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Concurrency and lifecycle tests for {@link TimerService} (Milestone 5).
 */
class TimerServiceTest {

    private final TimerService timerService = new TimerService(20L);

    @AfterEach
    void tearDown() {
        timerService.shutdown();
    }

    @Test
    void countdownTicksAndFiresTimeoutExactlyOnce() throws InterruptedException {
        CountDownLatch timeoutLatch = new CountDownLatch(1);
        AtomicInteger timeoutCount = new AtomicInteger(0);
        AtomicInteger tickCount = new AtomicInteger(0);

        timerService.startMillis(250L, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
                tickCount.incrementAndGet();
            }

            @Override
            public void onTimeout() {
                timeoutCount.incrementAndGet();
                timeoutLatch.countDown();
            }
        });

        assertTrue(timeoutLatch.await(2, TimeUnit.SECONDS), "Timer should expire within 2 seconds.");
        Thread.sleep(100);
        assertTrue(tickCount.get() >= 2);
        assertEquals(1, timeoutCount.get(), "Timeout callback must fire exactly once.");
        assertFalse(timerService.isRunning());
    }

    @Test
    void stopCancelsCountdownBeforeTimeout() throws InterruptedException {
        AtomicInteger timeoutCount = new AtomicInteger(0);
        CountDownLatch firstTick = new CountDownLatch(1);

        timerService.startMillis(300L, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
                firstTick.countDown();
            }

            @Override
            public void onTimeout() {
                timeoutCount.incrementAndGet();
            }
        });

        assertTrue(firstTick.await(1, TimeUnit.SECONDS));
        timerService.stop();
        Thread.sleep(450);

        assertEquals(0, timeoutCount.get(), "Stopped timer must never trigger timeout.");
        assertFalse(timerService.isRunning());
    }

    @Test
    void pausePreservesRemainingTimeAndResumeCompletesCountdown() throws InterruptedException {
        AtomicInteger timeoutCount = new AtomicInteger(0);
        CountDownLatch timeoutLatch = new CountDownLatch(1);
        CountDownLatch firstTick = new CountDownLatch(1);

        timerService.startMillis(400L, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
                firstTick.countDown();
            }

            @Override
            public void onTimeout() {
                timeoutCount.incrementAndGet();
                timeoutLatch.countDown();
            }
        });

        assertTrue(firstTick.await(1, TimeUnit.SECONDS));
        Thread.sleep(100);
        timerService.pause();

        assertTrue(timerService.isPaused());
        assertFalse(timerService.isRunning());
        long remainingWhilePaused = timerService.getRemainingMillis();
        assertTrue(remainingWhilePaused > 100 && remainingWhilePaused <= 350);

        // Wait longer than the original 400ms duration while paused; must NOT time out
        Thread.sleep(450);
        assertEquals(0, timeoutCount.get(), "Paused timer must not expire.");
        assertEquals(remainingWhilePaused, timerService.getRemainingMillis());

        timerService.resume();
        assertFalse(timerService.isPaused());
        assertTrue(timerService.isRunning());

        assertTrue(timeoutLatch.await(2, TimeUnit.SECONDS), "Resumed timer should finish and fire timeout.");
        assertEquals(1, timeoutCount.get());
    }

    @Test
    void restartingTimerSupersedesPreviousTask() throws InterruptedException {
        AtomicInteger oldTimeouts = new AtomicInteger(0);
        AtomicInteger newTimeouts = new AtomicInteger(0);
        CountDownLatch newLatch = new CountDownLatch(1);

        timerService.startMillis(150L, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
            }

            @Override
            public void onTimeout() {
                oldTimeouts.incrementAndGet();
            }
        });

        Thread.sleep(40);

        // Restart immediately with a longer timer; old 150ms task must not fire
        timerService.startMillis(350L, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
            }

            @Override
            public void onTimeout() {
                newTimeouts.incrementAndGet();
                newLatch.countDown();
            }
        });

        assertTrue(newLatch.await(2, TimeUnit.SECONDS));
        Thread.sleep(100);
        assertEquals(0, oldTimeouts.get(), "Old timer generation must be cancelled.");
        assertEquals(1, newTimeouts.get(), "New timer generation must fire once.");
    }

    @Test
    void shutdownPreventsFurtherStartsAndStopsScheduler() {
        timerService.shutdown();
        assertTrue(timerService.isShutdown());
        assertThrows(IllegalStateException.class, () -> timerService.start(5, new TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
            }

            @Override
            public void onTimeout() {
            }
        }));
    }
}
