package com.wordscramble.game.service;

import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameStats;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Thread-safe service that calculates round points and maintains game statistics.
 *
 * <p>Core formula:
 * <pre>
 *   Base Round Points = (Base Points + (Remaining Seconds * Time Bonus Per Second)) * Difficulty Multiplier
 *   Final Round Points = max(0, Base Round Points - Hint Penalty + Combo Bonus)
 * </pre>
 *
 * <p>All state-mutating methods are {@code synchronized} and track completed round
 * numbers in {@code scoredRounds} to guarantee at most one outcome per round even
 * under concurrent submissions and timer expirations.</p>
 */
public class ScoreService {

    /**
     * Breakdown of points earned for a single round (useful for UI feedback and testing).
     */
    public static final class ScoreBreakdown {
        private final int basePoints;
        private final int timeBonus;
        private final int multiplier;
        private final int hintPenalty;
        private final int comboBonus;
        private final int finalPoints;
        private final boolean applied;

        public ScoreBreakdown(
                int basePoints,
                int timeBonus,
                int multiplier,
                int hintPenalty,
                int comboBonus,
                int finalPoints,
                boolean applied) {
            this.basePoints = basePoints;
            this.timeBonus = timeBonus;
            this.multiplier = multiplier;
            this.hintPenalty = hintPenalty;
            this.comboBonus = comboBonus;
            this.finalPoints = finalPoints;
            this.applied = applied;
        }

        public static ScoreBreakdown duplicateIgnored() {
            return new ScoreBreakdown(0, 0, 1, 0, 0, 0, false);
        }

        public int getBasePoints() {
            return basePoints;
        }

        public int getTimeBonus() {
            return timeBonus;
        }

        public int getMultiplier() {
            return multiplier;
        }

        public int getHintPenalty() {
            return hintPenalty;
        }

        public int getComboBonus() {
            return comboBonus;
        }

        public int getFinalPoints() {
            return finalPoints;
        }

        public boolean isApplied() {
            return applied;
        }
    }

    private final GameConfig config;
    private final GameStats stats;
    private final Set<Integer> completedRounds;

    public ScoreService(GameConfig config) {
        this.config = Objects.requireNonNull(config, "GameConfig must not be null.");
        this.stats = new GameStats();
        this.completedRounds = new HashSet<>();
    }

    /**
     * Resets all scores, streaks, statistics, and completed-round guards for a new game.
     */
    public synchronized void reset() {
        stats.reset();
        completedRounds.clear();
    }

    /**
     * Pure calculation helper for round points (does not mutate stats).
     *
     * @param remainingSeconds whole seconds remaining on the countdown
     * @param hintsUsedInRound number of hints revealed in this round
     * @param upcomingStreak   streak count including this correct answer (1 for first)
     * @return calculated {@link ScoreBreakdown}
     */
    public ScoreBreakdown calculateRoundPoints(int remainingSeconds, int hintsUsedInRound, int upcomingStreak) {
        int safeRemaining = Math.max(0, remainingSeconds);
        int safeHints = Math.max(0, hintsUsedInRound);

        int base = config.getBasePoints();
        int timeBonus = safeRemaining * config.getTimeBonusPerSecond();
        int multiplier = config.getDifficultyMultiplier();

        int multipliedScore = (base + timeBonus) * multiplier;
        int totalHintPenalty = safeHints * config.getHintPenalty();
        int combo = (config.isComboEnabled() && upcomingStreak >= 2) ? config.getComboBonus() : 0;

        int finalPoints = Math.max(0, multipliedScore - totalHintPenalty + combo);

        return new ScoreBreakdown(base, timeBonus, multiplier, totalHintPenalty, combo, finalPoints, true);
    }

    /**
     * Awards points for a correctly solved round and updates stats atomically.
     * If {@code roundNumber} has already been completed, this call is safely ignored.
     *
     * @param roundNumber        1-based round index
     * @param remainingSeconds   remaining seconds when solved
     * @param responseTimeMillis elapsed time spent in this round (ms)
     * @param hintsUsedInRound   number of hints used during this round
     * @return breakdown of awarded points, or {@link ScoreBreakdown#duplicateIgnored()} if already scored
     */
    public synchronized ScoreBreakdown recordCorrectAnswer(
            int roundNumber,
            int remainingSeconds,
            long responseTimeMillis,
            int hintsUsedInRound) {

        if (!completedRounds.add(roundNumber)) {
            return ScoreBreakdown.duplicateIgnored();
        }

        int upcomingStreak = stats.getCurrentStreak() + 1;
        ScoreBreakdown breakdown = calculateRoundPoints(remainingSeconds, hintsUsedInRound, upcomingStreak);

        stats.recordCorrectAnswer(responseTimeMillis);
        stats.addScore(breakdown.getFinalPoints());
        return breakdown;
    }

    /**
     * Records a round timeout (0 points awarded, streak reset).
     * Duplicate calls for the same round are ignored.
     *
     * @param roundNumber         1-based round index
     * @param roundDurationMillis full round duration in milliseconds
     * @return {@code true} if recorded, {@code false} if round was already completed
     */
    public synchronized boolean recordTimeout(int roundNumber, long roundDurationMillis) {
        if (!completedRounds.add(roundNumber)) {
            return false;
        }
        stats.recordTimeout(roundDurationMillis);
        return true;
    }

    /**
     * Records an explicit incorrect round completion (if applicable).
     * Note: wrong guesses mid-round can either allow retrying until timeout or record a miss;
     * this method records a completed round miss once per roundNumber.
     *
     * @param roundNumber        1-based round index
     * @param responseTimeMillis elapsed round time in milliseconds
     * @return {@code true} if recorded, {@code false} if round was already completed
     */
    public synchronized boolean recordIncorrectRound(int roundNumber, long responseTimeMillis) {
        if (!completedRounds.add(roundNumber)) {
            return false;
        }
        stats.recordIncorrectAnswer(responseTimeMillis);
        return true;
    }

    /**
     * Records a skipped word (0 points awarded, streak reset).
     *
     * @param roundNumber 1-based round index
     * @return {@code true} if recorded, {@code false} if round was already completed
     */
    public synchronized boolean recordSkip(int roundNumber) {
        if (!completedRounds.add(roundNumber)) {
            return false;
        }
        stats.recordSkip();
        return true;
    }

    /**
     * Increments the total hint usage counter.
     */
    public synchronized void recordHintUsed() {
        stats.recordHintUsed();
    }

    /**
     * Checks whether a given round has already had a final scoring/completion outcome recorded.
     */
    public synchronized boolean isRoundCompleted(int roundNumber) {
        return completedRounds.contains(roundNumber);
    }

    /**
     * @return current total score
     */
    public synchronized int getCurrentScore() {
        return stats.getCurrentScore();
    }

    /**
     * @return thread-safe snapshot of all current game statistics
     */
    public synchronized GameStats getStatsSnapshot() {
        return stats.copy();
    }
}
