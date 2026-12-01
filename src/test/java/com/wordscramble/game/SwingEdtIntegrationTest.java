package com.wordscramble.game;

import com.wordscramble.game.controller.GameController;
import com.wordscramble.game.controller.GameController.GameEventListener;
import com.wordscramble.game.controller.GameController.RoundOutcome;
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

import javax.swing.SwingUtilities;
import java.util.Collections;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies that when {@link GameController} is configured with
 * {@code SwingUtilities::invokeLater}, all timer and game callbacks
 * arrive strictly on the Swing Event Dispatch Thread (EDT) (Milestone 8).
 */
class SwingEdtIntegrationTest {

    private GameController controller;

    @AfterEach
    void tearDown() {
        if (controller != null) {
            controller.shutdown();
        }
    }

    @Test
    void allControllerCallbacksExecuteOnSwingEventDispatchThread() throws InterruptedException {
        GameConfig config = new GameConfig();
        config.setTotalRounds(1);
        config.setTimePerRoundSeconds(1);

        controller = new GameController(
                config,
                new Player("EdtTester"),
                new WordService(() -> Collections.singletonList(new Word("SWING", WordCategory.PROGRAMMING)), new Random(1)),
                new ScrambleService(new Random(2)),
                new AnswerValidationService(),
                new TimerService(30L),
                SwingUtilities::invokeLater,
                0L
        );

        AtomicBoolean allCallbacksOnEdt = new AtomicBoolean(true);
        AtomicBoolean sawTimerTick = new AtomicBoolean(false);
        CountDownLatch gameOverLatch = new CountDownLatch(1);

        controller.setEventListener(new GameEventListener() {
            private void checkEdt() {
                if (!SwingUtilities.isEventDispatchThread()) {
                    allCallbacksOnEdt.set(false);
                }
            }

            @Override
            public void onStateChanged(GameState newState) {
                checkEdt();
            }

            @Override
            public void onRoundStarted(RoundSnapshot round) {
                checkEdt();
            }

            @Override
            public void onTimerTick(int remainingSeconds, long remainingMillis, long totalDurationMillis, int roundNumber) {
                checkEdt();
                sawTimerTick.set(true);
            }

            @Override
            public void onFeedback(String message, boolean positive) {
                checkEdt();
            }

            @Override
            public void onHintUpdated(String hintText, int hintsUsedThisRound) {
                checkEdt();
            }

            @Override
            public void onRoundCompleted(RoundOutcome outcome) {
                checkEdt();
            }

            @Override
            public void onGameOver(GameStats finalStats, int bestScore, boolean isNewBest) {
                checkEdt();
                gameOverLatch.countDown();
            }
        });

        SwingUtilities.invokeLater(controller::startGame);

        assertTrue(gameOverLatch.await(3, TimeUnit.SECONDS), "Game should finish via timer on EDT.");
        assertTrue(sawTimerTick.get(), "Should have received timer ticks on EDT.");
        assertTrue(allCallbacksOnEdt.get(), "Every callback from background timer/transition threads must run on EDT.");
    }

    @Test
    void mainFrameBuildsAllScreensCleanlyOnEdtWhenDisplayAvailable(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws Exception {
        if (java.awt.GraphicsEnvironment.isHeadless()) {
            return;
        }
        GameConfig config = new GameConfig();
        Player player = new Player("SwingSmoke");
        controller = new GameController(config, player, SwingUtilities::invokeLater);
        com.wordscramble.game.persistence.FileManager fm = new com.wordscramble.game.persistence.FileManager(
                tempDir.resolve("scores.csv"),
                tempDir.resolve("settings.properties"),
                10
        );

        SwingUtilities.invokeAndWait(() -> {
            com.wordscramble.game.ui.MainFrame frame = new com.wordscramble.game.ui.MainFrame(config, player, controller, fm);
            frame.showScreen(com.wordscramble.game.ui.MainFrame.SCREEN_HOW_TO_PLAY);
            frame.showScreen(com.wordscramble.game.ui.MainFrame.SCREEN_HIGH_SCORES);
            frame.showScreen(com.wordscramble.game.ui.MainFrame.SCREEN_SETTINGS);
            frame.showScreen(com.wordscramble.game.ui.MainFrame.SCREEN_HOME);
            frame.dispose();
        });
    }
}
