package com.wordscramble.game.model;

import com.wordscramble.game.util.Constants;

/**
 * Defines supported game difficulty tiers.
 *
 * <p>Each tier provides default round duration and score multiplier values.
 * {@link #EASY} is the default mode configured for Tangle.</p>
 */
public enum Difficulty {
    EASY("Easy", Constants.DEFAULT_EASY_TIME_SECONDS, Constants.DEFAULT_EASY_MULTIPLIER),
    MEDIUM("Medium", 12, 2),
    HARD("Hard", 10, 3);

    private final String displayName;
    private final int defaultTimeSeconds;
    private final int defaultMultiplier;

    Difficulty(String displayName, int defaultTimeSeconds, int defaultMultiplier) {
        this.displayName = displayName;
        this.defaultTimeSeconds = defaultTimeSeconds;
        this.defaultMultiplier = defaultMultiplier;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getDefaultTimeSeconds() {
        return defaultTimeSeconds;
    }

    public int getDefaultMultiplier() {
        return defaultMultiplier;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
