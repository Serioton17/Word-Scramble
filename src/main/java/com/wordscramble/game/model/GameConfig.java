package com.wordscramble.game.model;

import com.wordscramble.game.util.Constants;

import java.util.Objects;

/**
 * Holds all configurable rules for a Tangle game session.
 *
 * <p>No gameplay rule should be hardcoded in controllers, services, or UI panels;
 * components should read values from an instance of {@code GameConfig}.</p>
 */
public class GameConfig {

    private int totalRounds;
    private int timePerRoundSeconds;
    private int basePoints;
    private int timeBonusPerSecond;
    private int difficultyMultiplier;
    private int hintPenalty;
    private int comboBonus;
    private boolean comboEnabled;
    private boolean autoSaveHighScore;
    private Difficulty difficulty;
    private WordCategory selectedCategory; // null indicates "All Categories"

    /**
     * Creates a configuration initialized with default Easy-mode settings.
     */
    public GameConfig() {
        resetToDefaults();
    }

    /**
     * Resets all settings back to project defaults defined in {@link Constants}.
     */
    public final void resetToDefaults() {
        this.difficulty = Difficulty.EASY;
        this.totalRounds = Constants.DEFAULT_TOTAL_ROUNDS;
        this.timePerRoundSeconds = Constants.DEFAULT_EASY_TIME_SECONDS;
        this.basePoints = Constants.DEFAULT_BASE_POINTS;
        this.timeBonusPerSecond = Constants.DEFAULT_TIME_BONUS_PER_SECOND;
        this.difficultyMultiplier = Constants.DEFAULT_EASY_MULTIPLIER;
        this.hintPenalty = Constants.DEFAULT_HINT_PENALTY;
        this.comboBonus = Constants.DEFAULT_COMBO_BONUS;
        this.comboEnabled = true;
        this.autoSaveHighScore = true;
        this.selectedCategory = null;
    }

    public int getTotalRounds() {
        return totalRounds;
    }

    public void setTotalRounds(int totalRounds) {
        if (totalRounds <= 0) {
            throw new IllegalArgumentException("Total rounds must be positive.");
        }
        this.totalRounds = totalRounds;
    }

    public int getTimePerRoundSeconds() {
        return timePerRoundSeconds;
    }

    public void setTimePerRoundSeconds(int timePerRoundSeconds) {
        if (timePerRoundSeconds <= 0) {
            throw new IllegalArgumentException("Time per round must be positive.");
        }
        this.timePerRoundSeconds = timePerRoundSeconds;
    }

    public int getBasePoints() {
        return basePoints;
    }

    public void setBasePoints(int basePoints) {
        if (basePoints < 0) {
            throw new IllegalArgumentException("Base points cannot be negative.");
        }
        this.basePoints = basePoints;
    }

    public int getTimeBonusPerSecond() {
        return timeBonusPerSecond;
    }

    public void setTimeBonusPerSecond(int timeBonusPerSecond) {
        if (timeBonusPerSecond < 0) {
            throw new IllegalArgumentException("Time bonus per second cannot be negative.");
        }
        this.timeBonusPerSecond = timeBonusPerSecond;
    }

    public int getDifficultyMultiplier() {
        return difficultyMultiplier;
    }

    public void setDifficultyMultiplier(int difficultyMultiplier) {
        if (difficultyMultiplier <= 0) {
            throw new IllegalArgumentException("Difficulty multiplier must be at least 1.");
        }
        this.difficultyMultiplier = difficultyMultiplier;
    }

    public int getHintPenalty() {
        return hintPenalty;
    }

    public void setHintPenalty(int hintPenalty) {
        if (hintPenalty < 0) {
            throw new IllegalArgumentException("Hint penalty cannot be negative.");
        }
        this.hintPenalty = hintPenalty;
    }

    public int getComboBonus() {
        return comboBonus;
    }

    public void setComboBonus(int comboBonus) {
        if (comboBonus < 0) {
            throw new IllegalArgumentException("Combo bonus cannot be negative.");
        }
        this.comboBonus = comboBonus;
    }

    public boolean isComboEnabled() {
        return comboEnabled;
    }

    public void setComboEnabled(boolean comboEnabled) {
        this.comboEnabled = comboEnabled;
    }

    public boolean isAutoSaveHighScore() {
        return autoSaveHighScore;
    }

    public void setAutoSaveHighScore(boolean autoSaveHighScore) {
        this.autoSaveHighScore = autoSaveHighScore;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    /**
     * Updates the difficulty and applies that difficulty's default round duration
     * and score multiplier.
     *
     * @param difficulty target difficulty (non-null)
     */
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = Objects.requireNonNull(difficulty, "Difficulty must not be null.");
        this.timePerRoundSeconds = difficulty.getDefaultTimeSeconds();
        this.difficultyMultiplier = difficulty.getDefaultMultiplier();
    }

    public WordCategory getSelectedCategory() {
        return selectedCategory;
    }

    /**
     * Sets the category filter, or {@code null} for all categories.
     *
     * @param selectedCategory category filter or {@code null}
     */
    public void setSelectedCategory(WordCategory selectedCategory) {
        this.selectedCategory = selectedCategory;
    }
}
