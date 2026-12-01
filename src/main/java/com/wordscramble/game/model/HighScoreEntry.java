package com.wordscramble.game.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Immutable record representing a single saved entry on the Tangle leaderboard.
 */
public final class HighScoreEntry implements Comparable<HighScoreEntry> {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String playerName;
    private final int score;
    private final Difficulty difficulty;
    private final String date;
    private final int correctAnswers;
    private final double accuracyPercentage;

    public HighScoreEntry(
            String playerName,
            int score,
            Difficulty difficulty,
            String date,
            int correctAnswers,
            double accuracyPercentage) {
        this.playerName = sanitize(playerName, Player.DEFAULT_PLAYER_NAME);
        this.score = Math.max(0, score);
        this.difficulty = Objects.requireNonNull(difficulty, "Difficulty must not be null.");
        this.date = sanitize(date, LocalDateTime.now().format(DATE_FORMATTER));
        this.correctAnswers = Math.max(0, correctAnswers);
        this.accuracyPercentage = Math.max(0.0, Math.min(100.0, accuracyPercentage));
    }

    /**
     * Convenience factory using the current local timestamp.
     */
    public static HighScoreEntry createNow(
            String playerName,
            int score,
            Difficulty difficulty,
            int correctAnswers,
            double accuracyPercentage) {
        String now = LocalDateTime.now().format(DATE_FORMATTER);
        return new HighScoreEntry(playerName, score, difficulty, now, correctAnswers, accuracyPercentage);
    }

    public String getPlayerName() {
        return playerName;
    }

    public int getScore() {
        return score;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public String getDate() {
        return date;
    }

    public int getCorrectAnswers() {
        return correctAnswers;
    }

    public double getAccuracyPercentage() {
        return accuracyPercentage;
    }

    @Override
    public int compareTo(HighScoreEntry other) {
        int scoreCmp = Integer.compare(other.score, this.score);
        if (scoreCmp != 0) {
            return scoreCmp;
        }
        int accCmp = Double.compare(other.accuracyPercentage, this.accuracyPercentage);
        if (accCmp != 0) {
            return accCmp;
        }
        return Integer.compare(other.correctAnswers, this.correctAnswers);
    }

    private static String sanitize(String value, String fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        return value.trim().replace(",", " ");
    }
}
