package com.wordscramble.game.controller;

import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameState;
import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.model.Word;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.service.AnswerValidationService;
import com.wordscramble.game.service.AnswerValidationService.ValidationResult;
import com.wordscramble.game.service.ScrambleService;
import com.wordscramble.game.service.ScoreService;
import com.wordscramble.game.service.ScoreService.ScoreBreakdown;
import com.wordscramble.game.service.TimerService;
import com.wordscramble.game.service.WordService;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Central coordinator for Tangle's game lifecycle, round state transitions,
 * hints, scoring, and timer synchronization.
 *
 * <p>Thread-safety design:
 * <ul>
 *   <li>All state transitions are guarded by {@code synchronized} methods on this controller.</li>
 *   <li>Each round owns a unique {@code roundSequence} ID and an {@link AtomicBoolean}
 *       completion flag ({@code roundFinished}) so Submit, Skip, and Timeout can never
 *       complete or score the same round more than once.</li>
 *   <li>All UI listener notifications are dispatched through {@code uiDispatcher}
 *       (e.g., {@code SwingUtilities::invokeLater} in production) so Swing components
 *       are never touched from background timer threads.</li>
 * </ul>
 */
public class GameController {

    /**
     * Outcome classification for a finished round.
     */
    public enum RoundOutcomeType {
        SOLVED,
        TIMEOUT,
        SKIPPED
    }

    /**
     * Immutable data snapshot sent to the UI when a new round starts.
     */
    public static final class RoundSnapshot {
        private final int roundNumber;
        private final int totalRounds;
        private final String scrambledWord;
        private final int wordLength;
        private final WordCategory category;
        private final int durationSeconds;
        private final int currentScore;
        private final int currentStreak;

        public RoundSnapshot(
                int roundNumber,
                int totalRounds,
                String scrambledWord,
                int wordLength,
                WordCategory category,
                int durationSeconds,
                int currentScore,
                int currentStreak) {
            this.roundNumber = roundNumber;
            this.totalRounds = totalRounds;
            this.scrambledWord = scrambledWord;
            this.wordLength = wordLength;
            this.category = category;
            this.durationSeconds = durationSeconds;
            this.currentScore = currentScore;
            this.currentStreak = currentStreak;
        }

        public int getRoundNumber() {
            return roundNumber;
        }

        public int getTotalRounds() {
            return totalRounds;
        }

        public String getScrambledWord() {
            return scrambledWord;
        }

        public int getWordLength() {
            return wordLength;
        }

        public WordCategory getCategory() {
            return category;
        }

        public int getDurationSeconds() {
            return durationSeconds;
        }

        public int getCurrentScore() {
            return currentScore;
        }

        public int getCurrentStreak() {
            return currentStreak;
        }
    }

    /**
     * Immutable summary sent to the UI when a round ends.
     */
    public static final class RoundOutcome {
        private final int roundNumber;
        private final RoundOutcomeType outcomeType;
        private final String originalWord;
        private final ScoreBreakdown scoreBreakdown;
        private final GameStats statsSnapshot;
        private final boolean hasNextRound;

        public RoundOutcome(
                int roundNumber,
                RoundOutcomeType outcomeType,
                String originalWord,
                ScoreBreakdown scoreBreakdown,
                GameStats statsSnapshot,
                boolean hasNextRound) {
            this.roundNumber = roundNumber;
            this.outcomeType = outcomeType;
            this.originalWord = originalWord;
            this.scoreBreakdown = scoreBreakdown;
            this.statsSnapshot = statsSnapshot;
            this.hasNextRound = hasNextRound;
        }

        public int getRoundNumber() {
            return roundNumber;
        }

        public RoundOutcomeType getOutcomeType() {
            return outcomeType;
        }

        public String getOriginalWord() {
            return originalWord;
        }

        public ScoreBreakdown getScoreBreakdown() {
            return scoreBreakdown;
        }

        public GameStats getStatsSnapshot() {
            return statsSnapshot;
        }

        public boolean hasNextRound() {
            return hasNextRound;
        }
    }

    /**
     * Listener implemented by the UI layer (or test doubles) to react to game events.
     * All methods are invoked on the configured {@code uiDispatcher}.
     */
    public interface GameEventListener {
        void onStateChanged(GameState newState);

        void onRoundStarted(RoundSnapshot round);

        void onTimerTick(int remainingSeconds, long remainingMillis, long totalDurationMillis, int roundNumber);

        void onFeedback(String message, boolean positive);

        void onHintUpdated(String hintText, int hintsUsedThisRound);

        void onRoundCompleted(RoundOutcome outcome);

        void onGameOver(GameStats finalStats, int bestScore, boolean isNewBest);
    }

    /**
     * Optional persistence hook invoked when a game finishes normally.
     */
    @FunctionalInterface
    public interface GameOverSaver {
        void saveGameResult(Player player, GameConfig config, GameStats stats);
    }

    private static final long DEFAULT_ROUND_TRANSITION_DELAY_MS = 1400L;

    private final GameConfig config;
    private final Player player;
    private final WordService wordService;
    private final ScrambleService scrambleService;
    private final AnswerValidationService validationService;
    private final ScoreService scoreService;
    private final TimerService timerService;
    private final Executor uiDispatcher;
    private final long roundTransitionDelayMillis;
    private final ScheduledExecutorService transitionScheduler;
    private final Random hintRandom = new Random();

    private GameEventListener eventListener;
    private GameOverSaver gameOverSaver;

    private GameState gameState = GameState.MENU;
    private int currentRound = 0;
    private long roundSequence = 0L;
    private Word currentWord;
    private String currentScrambledWord;
    private AtomicBoolean roundFinished = new AtomicBoolean(false);
    private ScheduledFuture<?> pendingTransitionTask;

    // Per-round hint tracking
    private int hintsUsedThisRound = 0;
    private boolean categoryHintRevealed = false;
    private final Set<Integer> revealedLetterIndices = new HashSet<>();

    /**
     * Creates a {@code GameController} with standard services and a caller-supplied UI dispatcher
     * (pass {@code SwingUtilities::invokeLater} for Swing applications).
     */
    public GameController(GameConfig config, Player player, Executor uiDispatcher) {
        this(
                config,
                player,
                new WordService(),
                new ScrambleService(),
                new AnswerValidationService(),
                new TimerService(),
                uiDispatcher,
                DEFAULT_ROUND_TRANSITION_DELAY_MS
        );
    }

    /**
     * Full constructor supporting dependency injection for unit and concurrency testing.
     */
    public GameController(
            GameConfig config,
            Player player,
            WordService wordService,
            ScrambleService scrambleService,
            AnswerValidationService validationService,
            TimerService timerService,
            Executor uiDispatcher,
            long roundTransitionDelayMillis) {
        this.config = Objects.requireNonNull(config, "GameConfig must not be null.");
        this.player = Objects.requireNonNull(player, "Player must not be null.");
        this.wordService = Objects.requireNonNull(wordService, "WordService must not be null.");
        this.scrambleService = Objects.requireNonNull(scrambleService, "ScrambleService must not be null.");
        this.validationService = Objects.requireNonNull(validationService, "AnswerValidationService must not be null.");
        this.timerService = Objects.requireNonNull(timerService, "TimerService must not be null.");
        this.uiDispatcher = Objects.requireNonNull(uiDispatcher, "UI dispatcher must not be null.");
        this.scoreService = new ScoreService(config);
        this.roundTransitionDelayMillis = Math.max(0L, roundTransitionDelayMillis);
        this.transitionScheduler = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "tangle-transition-thread");
            thread.setDaemon(true);
            return thread;
        });
    }

    public synchronized void setEventListener(GameEventListener listener) {
        this.eventListener = listener;
    }

    public synchronized void setGameOverSaver(GameOverSaver saver) {
        this.gameOverSaver = saver;
    }

    /**
     * Starts a fresh game session from round 1.
     */
    public synchronized void startGame() {
        cancelPendingTransition();
        timerService.stop();
        wordService.resetUsedWords();
        scoreService.reset();

        this.currentRound = 0;
        this.currentWord = null;
        this.currentScrambledWord = null;
        setStateInternal(GameState.READY);

        startNextRoundInternal();
    }

    /**
     * Restarts the current game cleanly from round 1, cancelling any active timers.
     */
    public synchronized void restartGame() {
        startGame();
    }

    /**
     * Returns to the main menu, stopping active timers and discarding the active round.
     */
    public synchronized void returnToMenu() {
        cancelPendingTransition();
        timerService.stop();
        this.roundSequence++;
        this.roundFinished.set(true);
        setStateInternal(GameState.MENU);
    }

    /**
     * Validates a player's submitted answer.
     * Ignored unless the game is currently in {@link GameState#PLAYING}.
     */
    public synchronized void submitAnswer(String userInput) {
        if (gameState != GameState.PLAYING || currentWord == null) {
            return;
        }

        ValidationResult validation = validationService.validateAnswer(userInput, currentWord);
        if (validation.isEmpty()) {
            dispatchFeedback(validation.getFeedbackMessage(), false);
            return;
        }

        if (!validation.isCorrect()) {
            dispatchFeedback(validation.getFeedbackMessage(), false);
            return;
        }

        // Atomic guard ensures only one thread/event can complete this round
        if (!roundFinished.compareAndSet(false, true)) {
            return;
        }

        long elapsedMillis = timerService.getElapsedMillis();
        int remainingSeconds = timerService.getRemainingSeconds();
        timerService.stop();

        ScoreBreakdown breakdown = scoreService.recordCorrectAnswer(
                currentRound,
                remainingSeconds,
                elapsedMillis,
                hintsUsedThisRound
        );
        player.updateBestScore(scoreService.getCurrentScore());

        completeRoundInternal(RoundOutcomeType.SOLVED, breakdown);
    }

    /**
     * Skips the current word with 0 points awarded and advances to the next round.
     */
    public synchronized void skipWord() {
        if (gameState != GameState.PLAYING || currentWord == null) {
            return;
        }
        if (!roundFinished.compareAndSet(false, true)) {
            return;
        }

        timerService.stop();
        scoreService.recordSkip(currentRound);
        completeRoundInternal(RoundOutcomeType.SKIPPED, null);
    }

    /**
     * Reveals an incremental hint for the current round and applies the hint penalty.
     * Prevents repeated hints from revealing the entire word.
     */
    public synchronized void requestHint() {
        if (gameState != GameState.PLAYING || currentWord == null) {
            return;
        }

        String original = currentWord.getOriginalWord();
        // Keep at least 1 hidden letter (or 2 hidden letters for words of length >= 4)
        int minHiddenLetters = original.length() >= 4 ? 2 : 1;
        int maxRevealableLetters = Math.max(1, original.length() - minHiddenLetters);

        boolean granted = false;
        if (!categoryHintRevealed) {
            categoryHintRevealed = true;
            granted = true;
        } else if (!revealedLetterIndices.contains(0) && revealedLetterIndices.size() < maxRevealableLetters) {
            revealedLetterIndices.add(0);
            granted = true;
        } else if (revealedLetterIndices.size() < maxRevealableLetters) {
            List<Integer> hiddenIndices = new ArrayList<>();
            for (int i = 0; i < original.length(); i++) {
                if (!revealedLetterIndices.contains(i)) {
                    hiddenIndices.add(i);
                }
            }
            if (!hiddenIndices.isEmpty()) {
                int chosenIndex = hiddenIndices.get(hintRandom.nextInt(hiddenIndices.size()));
                revealedLetterIndices.add(chosenIndex);
                granted = true;
            }
        }

        if (!granted) {
            dispatchFeedback("No more hints available for this word!", false);
            return;
        }

        hintsUsedThisRound++;
        scoreService.recordHintUsed();

        String hintText = buildHintDisplayText(original);
        int usedCount = hintsUsedThisRound;
        dispatchToUi(listener -> listener.onHintUpdated(hintText, usedCount));
    }

    /**
     * Pauses the active round and preserves remaining countdown time.
     */
    public synchronized void pauseGame() {
        if (gameState != GameState.PLAYING) {
            return;
        }
        timerService.pause();
        setStateInternal(GameState.PAUSED);
    }

    /**
     * Resumes a paused round from its preserved remaining countdown time.
     */
    public synchronized void resumeGame() {
        if (gameState != GameState.PAUSED) {
            return;
        }
        setStateInternal(GameState.PLAYING);
        timerService.resume();
    }

    /**
     * Permanently shuts down background timer and transition executors.
     * Should be called when the application exits.
     */
    public synchronized void shutdown() {
        cancelPendingTransition();
        timerService.shutdown();
        transitionScheduler.shutdownNow();
    }

    public synchronized GameState getGameState() {
        return gameState;
    }

    public synchronized int getCurrentRound() {
        return currentRound;
    }

    public synchronized Word getCurrentWord() {
        return currentWord;
    }

    public synchronized String getCurrentScrambledWord() {
        return currentScrambledWord;
    }

    public synchronized int getHintsUsedThisRound() {
        return hintsUsedThisRound;
    }

    public synchronized int getRemainingSeconds() {
        return timerService.getRemainingSeconds();
    }

    public synchronized long getRemainingMillis() {
        return timerService.getRemainingMillis();
    }

    public GameConfig getConfig() {
        return config;
    }

    public Player getPlayer() {
        return player;
    }

    public ScoreService getScoreService() {
        return scoreService;
    }

    public GameStats getStatsSnapshot() {
        return scoreService.getStatsSnapshot();
    }

    private void startNextRoundInternal() {
        cancelPendingTransition();

        if (currentRound >= config.getTotalRounds()) {
            finishGameInternal();
            return;
        }

        this.currentRound++;
        this.roundSequence++;
        final long activeRoundSequence = this.roundSequence;
        final int activeRoundNumber = this.currentRound;

        this.currentWord = wordService.selectRandomWord(config.getSelectedCategory(), config.getDifficulty());
        this.currentScrambledWord = scrambleService.scramble(currentWord);
        this.roundFinished = new AtomicBoolean(false);

        // Reset per-round hint state
        this.hintsUsedThisRound = 0;
        this.categoryHintRevealed = false;
        this.revealedLetterIndices.clear();

        setStateInternal(GameState.PLAYING);

        int durationSeconds = config.getTimePerRoundSeconds();
        RoundSnapshot snapshot = new RoundSnapshot(
                activeRoundNumber,
                config.getTotalRounds(),
                currentScrambledWord,
                currentWord.getLength(),
                currentWord.getCategory(),
                durationSeconds,
                scoreService.getCurrentScore(),
                scoreService.getStatsSnapshot().getCurrentStreak()
        );
        dispatchToUi(listener -> listener.onRoundStarted(snapshot));

        timerService.start(durationSeconds, new TimerService.TimerListener() {
            @Override
            public void onTick(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
                // Only forward ticks belonging to the currently active round
                if (isRoundStillActive(activeRoundSequence)) {
                    dispatchToUi(listener -> listener.onTimerTick(
                            remainingSeconds,
                            remainingMillis,
                            totalDurationMillis,
                            activeRoundNumber
                    ));
                }
            }

            @Override
            public void onTimeout() {
                handleTimeout(activeRoundSequence);
            }
        });
    }

    private synchronized boolean isRoundStillActive(long expectedSequence) {
        return gameState == GameState.PLAYING && roundSequence == expectedSequence && !roundFinished.get();
    }

    private synchronized void handleTimeout(long expectedSequence) {
        if (gameState != GameState.PLAYING || roundSequence != expectedSequence) {
            return;
        }
        if (!roundFinished.compareAndSet(false, true)) {
            return;
        }

        long roundDurationMillis = TimeUnit.SECONDS.toMillis(config.getTimePerRoundSeconds());
        scoreService.recordTimeout(currentRound, roundDurationMillis);
        completeRoundInternal(RoundOutcomeType.TIMEOUT, null);
    }

    private void completeRoundInternal(RoundOutcomeType outcomeType, ScoreBreakdown breakdown) {
        setStateInternal(GameState.ROUND_COMPLETED);

        boolean hasNextRound = currentRound < config.getTotalRounds();
        RoundOutcome outcome = new RoundOutcome(
                currentRound,
                outcomeType,
                currentWord.getOriginalWord(),
                breakdown,
                scoreService.getStatsSnapshot(),
                hasNextRound
        );
        dispatchToUi(listener -> listener.onRoundCompleted(outcome));

        long expectedSequence = this.roundSequence;
        if (roundTransitionDelayMillis == 0L) {
            advanceAfterRound(expectedSequence);
        } else {
            this.pendingTransitionTask = transitionScheduler.schedule(
                    () -> advanceAfterRound(expectedSequence),
                    roundTransitionDelayMillis,
                    TimeUnit.MILLISECONDS
            );
        }
    }

    private synchronized void advanceAfterRound(long expectedSequence) {
        if (gameState != GameState.ROUND_COMPLETED || roundSequence != expectedSequence) {
            return;
        }
        startNextRoundInternal();
    }

    private void finishGameInternal() {
        timerService.stop();
        setStateInternal(GameState.GAME_OVER);

        GameStats finalStats = scoreService.getStatsSnapshot();
        int previousBest = player.getBestScore();
        player.updateBestScore(finalStats.getCurrentScore());
        boolean isNewBest = finalStats.getCurrentScore() > 0 && finalStats.getCurrentScore() >= previousBest;

        if (config.isAutoSaveHighScore() && gameOverSaver != null) {
            gameOverSaver.saveGameResult(player, config, finalStats);
        }

        int bestScore = player.getBestScore();
        dispatchToUi(listener -> listener.onGameOver(finalStats, bestScore, isNewBest));
    }

    private String buildHintDisplayText(String original) {
        StringBuilder sb = new StringBuilder();
        if (categoryHintRevealed) {
            sb.append("Category: ").append(currentWord.getCategory().getDisplayName());
        }
        if (!revealedLetterIndices.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("   |   ");
            }
            sb.append("Letters: ");
            for (int i = 0; i < original.length(); i++) {
                if (i > 0) {
                    sb.append(' ');
                }
                sb.append(revealedLetterIndices.contains(i) ? original.charAt(i) : '_');
            }
        }
        return sb.toString();
    }

    private void cancelPendingTransition() {
        if (pendingTransitionTask != null) {
            pendingTransitionTask.cancel(false);
            pendingTransitionTask = null;
        }
    }

    private void setStateInternal(GameState newState) {
        this.gameState = newState;
        dispatchToUi(listener -> listener.onStateChanged(newState));
    }

    private void dispatchFeedback(String message, boolean positive) {
        dispatchToUi(listener -> listener.onFeedback(message, positive));
    }

    private void dispatchToUi(java.util.function.Consumer<GameEventListener> action) {
        final GameEventListener target = this.eventListener;
        if (target != null) {
            uiDispatcher.execute(() -> action.accept(target));
        }
    }
}
