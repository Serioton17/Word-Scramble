package com.wordscramble.game.model;

/**
 * Supported word-bank categories in Tangle.
 */
public enum WordCategory {
    TECHNOLOGY("Technology"),
    PROGRAMMING("Programming"),
    SCIENCE("Science"),
    ANIMALS("Animals"),
    GEOGRAPHY("Geography"),
    GENERAL_KNOWLEDGE("General Knowledge");

    private final String displayName;

    WordCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
