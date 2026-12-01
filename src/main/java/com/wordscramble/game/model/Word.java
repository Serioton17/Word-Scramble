package com.wordscramble.game.model;

import java.util.Locale;
import java.util.Objects;

/**
 * Immutable model representing a single word entry in the Tangle word bank.
 *
 * <p>Each {@code Word} stores its normalized uppercase original text,
 * its {@link WordCategory}, and its {@link Difficulty} level.</p>
 */
public final class Word {

    private final String originalWord;
    private final WordCategory category;
    private final Difficulty difficulty;

    /**
     * Creates a new {@code Word} with default {@link Difficulty#EASY}.
     *
     * @param originalWord the unscrambled word text (must not be null or blank)
     * @param category     the word's category (must not be null)
     */
    public Word(String originalWord, WordCategory category) {
        this(originalWord, category, Difficulty.EASY);
    }

    /**
     * Creates a new {@code Word} with explicit category and difficulty.
     *
     * @param originalWord the unscrambled word text (must not be null or blank)
     * @param category     the word's category (must not be null)
     * @param difficulty   the word's difficulty tier (must not be null)
     */
    public Word(String originalWord, WordCategory category, Difficulty difficulty) {
        if (originalWord == null || originalWord.trim().isEmpty()) {
            throw new IllegalArgumentException("Original word must not be null or blank.");
        }
        this.originalWord = originalWord.trim().toUpperCase(Locale.ROOT);
        this.category = Objects.requireNonNull(category, "Category must not be null.");
        this.difficulty = Objects.requireNonNull(difficulty, "Difficulty must not be null.");
    }

    public String getOriginalWord() {
        return originalWord;
    }

    public WordCategory getCategory() {
        return category;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public int getLength() {
        return originalWord.length();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Word)) {
            return false;
        }
        Word other = (Word) o;
        return originalWord.equals(other.originalWord) && category == other.category;
    }

    @Override
    public int hashCode() {
        return Objects.hash(originalWord, category);
    }

    @Override
    public String toString() {
        return originalWord + " (" + category.getDisplayName() + ", " + difficulty.getDisplayName() + ")";
    }
}
