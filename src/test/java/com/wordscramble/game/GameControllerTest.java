package com.wordscramble.game;

import com.wordscramble.game.controller.GameController;
import com.wordscramble.game.controller.GameController.GameEventListener;
import com.wordscramble.game.controller.GameController.RoundOutcome;
import com.wordscramble.game.controller.GameController.RoundOutcomeType;
import com.wordscramble.game.controller.GameController.RoundSnapshot;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameState;
import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.model.Word;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.service.AnswerValidationService;
import com.wordscramble.game.service.ScrambleService;
import com.wordscramble.game.service.TimerService;
import com.wordscramble.game.service.WordService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration and concurrency tests for {@link GameController} (Milestone 6).
 */
class GameControllerTest {

    private GameController controller;

    @AfterEach
    void tearDown() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    private GameController createTestController(int totalRounds, int timeSeconds) {
        GameConfig config = new GameConfig();
        config.setTotalRounds(totalRounds);
        config.setTimePerRoundSeconds(timeSeconds);
        config.setComboEnabled(false);

        List<Word> words = Arrays.asList(
                new Word("JAVA", WordCategory.PROGRAMMING),
                new Word("CODE", WordCategory.PROGRAMMING),
                new Word("LOOP", WordCategory.PROGRAMMING)
        );
        WordService wordService = new WordService(() -> words, new Random(1));
        ScrambleService scrambleService = new ScrambleService(new Random(2));
        TimerService timerService = new TimerService(25L);

        controller = new GameController(
                config,
                new Player("Tester"),
                wordService,
                scrambleService,
                new AnswerValidationService(),
                timerService,
                Runnable::run,
                0L
        );
        return controller;
    }

    @Test
    void completeGameFlowAwardsScoreOnceAndReachesGameOver() {
        GameController gc = createTestController(2, 10);
        AtomicInteger gameOverCount = new AtomicInteger(0);
        AtomicReference<GameStats> finalStatsRef = new AtomicReference<>();

        gc.setEventListener(new GameEventListener() {
            @Override
            public void onStateChanged(GameState newState) {}

            @Override
            public void onRoundStarted(RoundSnapshot round) {}

            @Override
            public void onTimerTick(int remainingSeconds, long remainingMillis, long totalDurationMillis, int roundNumber) {}

            @Override
            public void onFeedback(String message, boolean positive) {}

            @Override
            public void onHintUpdated(String hintText, int hintsUsedThisRound) {}

            @Override
            public void onRoundCompleted(RoundOutcome outcome) {
                assertEquals(RoundOutcomeType.SOLVED, outcome.getOutcomeType());
            }

            @Override
            public void onGameOver(GameStats finalStats, int bestScore, boolean isNewBest) {
                gameOverCount.incrementAndGet();
                finalStatsRef.set(finalStats);
            }
        });

        gc.startGame();
        assertEquals(GameState.PLAYING, gc.getGameState());

        // Solve Round 1
        String round1Answer = gc.getCurrentWord().getOriginalWord();
        gc.submitAnswer("  " + round1Answer.toLowerCase() + "  ");

        // Rapid duplicate submission during transition cannot score again
        gc.submitAnswer(round1Answer);

        assertEquals(GameState.PLAYING, gc.getGameState());
        assertEquals(2, gc.getCurrentRound());

        // Solve Round 2 -> Game Over
        String round2Answer = gc.getCurrentWord().getOriginalWord();
        gc.submitAnswer(round2Answer);

        assertEquals(GameState.GAME_OVER, gc.getGameState());
        assertEquals(1, gameOverCount.get());
        assertEquals(2, finalStatsRef.get().getCorrectAnswers());
        assertTrue(finalStatsRef.get().getCurrentScore() > 0);
    }

    @Test
    void pauseBlocksSubmissionsAndResumeRestoresPlay() {
        GameController gc = createTestController(1, 10);
        gc.startGame();
        String answer = gc.getCurrentWord().getOriginalWord();

        gc.pauseGame();
        assertEquals(GameState.PAUSED, gc.getGameState());

        // Submitting while paused must be ignored
        gc.submitAnswer(answer);
        assertEquals(GameState.PAUSED, gc.getGameState());
        assertEquals(0, gc.getStatsSnapshot().getCorrectAnswers());

        gc.resumeGame();
        assertEquals(GameState.PLAYING, gc.getGameState());

        gc.submitAnswer(answer);
        assertEquals(GameState.GAME_OVER, gc.getGameState());
        assertEquals(1, gc.getStatsSnapshot().getCorrectAnswers());
    }

    @Test
    void hintsNeverRevealEntireWordAndRestartResetsEverything() {
        GameController gc = createTestController(2, 10);
        gc.startGame();

        // Request many hints for a 4-letter word; capped at Category + 2 letters (leaving 2 hidden)
        for (int i = 0; i < 6; i++) {
            gc.requestHint();
        }
        assertEquals(3, gc.getHintsUsedThisRound());

        gc.skipWord();
        assertEquals(1, gc.getStatsSnapshot().getSkippedWords());

        gc.restartGame();
        assertEquals(GameState.PLAYING, gc.getGameState());
        assertEquals(1, gc.getCurrentRound());
        assertEquals(0, gc.getHintsUsedThisRound());
        assertEquals(0, gc.getStatsSnapshot().getTotalRoundsCompleted());
        assertEquals(0, gc.getStatsSnapshot().getCurrentScore());
    }

    @Test
    void timeoutCompletesRoundAndRevealsOriginalWordOnce() throws InterruptedException {
        GameConfig config = new GameConfig();
        config.setTotalRounds(1);
        config.setTimePerRoundSeconds(1);

        List<Word> words = Arrays.asList(new Word("THREAD", WordCategory.PROGRAMMING));
        controller = new GameController(
                config,
                new Player("Tester"),
                new WordService(() -> words, new Random(1)),
                new ScrambleService(new Random(2)),
                new AnswerValidationService(),
                new TimerService(20L),
                Runnable::run,
                0L
        );

        CountDownLatch gameOverLatch = new CountDownLatch(1);
        AtomicReference<RoundOutcome> timeoutOutcome = new AtomicReference<>();

        controller.setEventListener(new GameEventListener() {
            @Override
            public void onStateChanged(GameState newState) {}

            @Override
            public void onRoundStarted(RoundSnapshot round) {}

            @Override
            public void onTimerTick(int remainingSeconds, long remainingMillis, long totalDurationMillis, int roundNumber) {}

            @Override
            public void onFeedback(String message, boolean positive) {}

            @Override
            public void onHintUpdated(String hintText, int hintsUsedThisRound) {}

            @Override
            public void onRoundCompleted(RoundOutcome outcome) {
                timeoutOutcome.set(outcome);
            }

            @Override
            public void onGameOver(GameStats finalStats, int bestScore, boolean isNewBest) {
                gameOverLatch.countDown();
            }
        });

        controller.startGame();
        assertTrue(gameOverLatch.await(3, TimeUnit.SECONDS), "Round should time out and end game.");
        assertNotNull(timeoutOutcome.get());
        assertEquals(RoundOutcomeType.TIMEOUT, timeoutOutcome.get().getOutcomeType());
        assertEquals("THREAD", timeoutOutcome.get().getOriginalWord());
        assertEquals(1, controller.getStatsSnapshot().getIncorrectAnswers());
    }

    @Test
    void concurrentSubmissionsAndSkipsAwardScoreAtMostOnce() throws InterruptedException {
        GameController gc = createTestController(1, 10);
        gc.startGame();
        String answer = gc.getCurrentWord().getOriginalWord();

        int threads = 8;
        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(threads);
        CountDownLatch readyLatch = new CountDownLatch(threads);
        CountDownLatch startGate = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);

        for (int i = 0; i < threads; i++) {
            final int idx = i;
            pool.submit(() -> {
                readyLatch.countDown();
                try {
                    startGate.await();
                    if (idx % 2 == 0) {
                        gc.submitAnswer(answer);
                    } else {
                        gc.skipWord();
                    }
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        assertTrue(readyLatch.await(2, TimeUnit.SECONDS));
        startGate.countDown();
        assertTrue(doneLatch.await(2, TimeUnit.SECONDS));
        pool.shutdownNow();

        assertEquals(GameState.GAME_OVER, gc.getGameState());
        assertEquals(1, gc.getStatsSnapshot().getTotalRoundsCompleted(),
                "Exactly one round outcome must be recorded despite concurrent callers.");
    }

    @Test
    void restartDuringRoundTransitionCancelsScheduledAdvance() throws InterruptedException {
        GameConfig config = new GameConfig();
        config.setTotalRounds(2);
        config.setTimePerRoundSeconds(10);

        List<Word> words = Arrays.asList(
                new Word("JAVA", WordCategory.PROGRAMMING),
                new Word("LOOP", WordCategory.PROGRAMMING)
        );
        controller = new GameController(
                config,
                new Player("Tester"),
                new WordService(() -> words, new Random(1)),
                new ScrambleService(new Random(2)),
                new AnswerValidationService(),
                new TimerService(25L),
                Runnable::run,
                250L
        );

        controller.startGame();
        String answer = controller.getCurrentWord().getOriginalWord();
        controller.submitAnswer(answer);
        assertEquals(GameState.ROUND_COMPLETED, controller.getGameState());

        // Restart immediately while the 250ms transition task is still pending
        controller.restartGame();
        Thread.sleep(350);

        assertEquals(GameState.PLAYING, controller.getGameState());
        assertEquals(1, controller.getCurrentRound(),
                "Cancelled transition from prior game must not advance the restarted round.");
    }
}
