package com.wordscramble.game.model;

/**
 * Holds aggregated statistics for a single game session.
 *
 * <p>Thread-safe updates are coordinated by {@code ScoreService} and
 * {@code GameController}; this class provides a clean immutable-style
 * snapshot via {@link #copy()} for safe delivery to the Swing UI.</p>
 */
public class GameStats {

    private int currentScore;
    private int correctAnswers;
    private int incorrectAnswers;
    private int skippedWords;
    private long totalResponseTimeMillis;
    private int answeredRoundsCount;
    private int currentStreak;
    private int bestStreak;
    private int hintsUsed;

    public GameStats() {
        reset();
    }

    public final void reset() {
        this.currentScore = 0;
        this.correctAnswers = 0;
        this.incorrectAnswers = 0;
        this.skippedWords = 0;
        this.totalResponseTimeMillis = 0L;
        this.answeredRoundsCount = 0;
        this.currentStreak = 0;
        this.bestStreak = 0;
        this.hintsUsed = 0;
    }

    public int getCurrentScore() {
        return currentScore;
    }

    public void addScore(int points) {
        this.currentScore += Math.max(0, points);
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public void recordCorrectAnswer(long responseTimeMillis) {
        this.correctAnswers++;
        this.currentStreak++;
        if (this.currentStreak > this.bestStreak) {
            this.bestStreak = this.currentStreak;
        }
        recordResponseTime(responseTimeMillis);
    }

    public int getIncorrectAnswers() {
        return incorrectAnswers;
    }

    public void recordIncorrectAnswer(long responseTimeMillis) {
        this.incorrectAnswers++;
        this.currentStreak = 0;
        recordResponseTime(responseTimeMillis);
    }

    public void recordTimeout(long roundDurationMillis) {
        this.incorrectAnswers++;
        this.currentStreak = 0;
        recordResponseTime(roundDurationMillis);
    }

    public int getSkippedWords() {
        return skippedWords;
    }

    public void recordSkip() {
        this.skippedWords++;
        this.currentStreak = 0;
    }

    public void recordHintUsed() {
        this.hintsUsed++;
    }

    public int getHintsUsed() {
        return hintsUsed;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public int getBestStreak() {
        return bestStreak;
    }

    public long getTotalResponseTimeMillis() {
        return totalResponseTimeMillis;
    }

    private void recordResponseTime(long responseTimeMillis) {
        this.totalResponseTimeMillis += Math.max(0L, responseTimeMillis);
        this.answeredRoundsCount++;
    }

    /**
     * @return total rounds completed (correct + incorrect + skipped)
     */
    public int getTotalRoundsCompleted() {
        return correctAnswers + incorrectAnswers + skippedWords;
    }

    /**
     * @return percentage of completed rounds solved correctly (0.0 to 100.0)
     */
    public double getAccuracyPercentage() {
        int total = getTotalRoundsCompleted();
        if (total == 0) {
            return 0.0;
        }
        return (correctAnswers * 100.0) / total;
    }

    /**
     * @return average response time in seconds across non-skipped rounds
     */
    public double getAverageResponseTimeSeconds() {
        if (answeredRoundsCount == 0) {
            return 0.0;
        }
        return (totalResponseTimeMillis / 1000.0) / answeredRoundsCount;
    }

    /**
     * Creates a snapshot copy so UI threads can read stats safely without races.
     *
     * @return independent copy of current statistics
     */
    public GameStats copy() {
        GameStats snapshot = new GameStats();
        snapshot.currentScore = this.currentScore;
        snapshot.correctAnswers = this.correctAnswers;
        snapshot.incorrectAnswers = this.incorrectAnswers;
        snapshot.skippedWords = this.skippedWords;
        snapshot.totalResponseTimeMillis = this.totalResponseTimeMillis;
        snapshot.answeredRoundsCount = this.answeredRoundsCount;
        snapshot.currentStreak = this.currentStreak;
        snapshot.bestStreak = this.bestStreak;
        snapshot.hintsUsed = this.hintsUsed;
        return snapshot;
    }
}
