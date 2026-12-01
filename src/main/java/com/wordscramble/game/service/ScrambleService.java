package com.wordscramble.game.service;

import com.wordscramble.game.model.Word;

import java.util.Arrays;
import java.util.Objects;
import java.util.Random;

/**
 * Responsible for scrambling words using the Fisher-Yates shuffle algorithm.
 *
 * <p>Algorithm summary:
 * <ol>
 *   <li>Convert the original word to a {@code char[]} copy (never mutating the source).</li>
 *   <li>Guard against edge cases (length &le; 1 or all identical characters) where no
 *       permutation can differ from the original.</li>
 *   <li>Apply Fisher-Yates shuffle up to {@value #MAX_SHUFFLE_ATTEMPTS} times until the
 *       result differs from the original word.</li>
 *   <li>If random shuffles happen to match the original (possible on 2-letter words),
 *       deterministically swap two distinct characters to guarantee difference without
 *       ever entering an infinite loop.</li>
 * </ol>
 */
public class ScrambleService {

    private static final int MAX_SHUFFLE_ATTEMPTS = 25;

    private final Random random;

    /**
     * Creates a {@code ScrambleService} using a standard {@link Random} generator.
     */
    public ScrambleService() {
        this(new Random());
    }

    /**
     * Creates a {@code ScrambleService} with a caller-supplied {@link Random}
     * (useful for deterministic unit tests).
     *
     * @param random non-null random number generator
     */
    public ScrambleService(Random random) {
        this.random = Objects.requireNonNull(random, "Random must not be null.");
    }

    /**
     * Scrambles the text of the given {@link Word} without modifying the {@code Word} itself.
     *
     * @param word non-null word model
     * @return scrambled string
     */
    public String scramble(Word word) {
        Objects.requireNonNull(word, "Word must not be null.");
        return scramble(word.getOriginalWord());
    }

    /**
     * Scrambles the provided word string.
     *
     * @param originalWord non-null, non-blank word to scramble
     * @return scrambled string guaranteed to have identical letter frequencies,
     *         and guaranteed to differ from {@code originalWord} whenever possible
     */
    public String scramble(String originalWord) {
        if (originalWord == null || originalWord.trim().isEmpty()) {
            throw new IllegalArgumentException("Word to scramble must not be null or blank.");
        }

        String trimmed = originalWord.trim();

        // Edge case: 1-letter words or words with all identical characters (e.g., "AAA")
        // cannot be rearranged into a different string. Return immediately to prevent an infinite loop.
        if (!canBeMeaningfullyScrambled(trimmed)) {
            return trimmed;
        }

        char[] chars = trimmed.toCharArray();
        String scrambled = trimmed;

        // Bound the number of random Fisher-Yates attempts so execution always terminates quickly
        for (int attempt = 0; attempt < MAX_SHUFFLE_ATTEMPTS; attempt++) {
            chars = trimmed.toCharArray();
            fisherYatesShuffle(chars);
            scrambled = new String(chars);
            if (!scrambled.equalsIgnoreCase(trimmed)) {
                return scrambled;
            }
        }

        // Deterministic fallback if all bounded random attempts matched the original
        // (for example, a 2-letter word like "GO" has a 50% chance per shuffle).
        forceDifferentArrangement(chars, trimmed);
        return new String(chars);
    }

    /**
     * Verifies whether {@code candidate} is an exact anagram of {@code original}
     * (same characters and frequencies, ignoring case).
     *
     * @param original  original word
     * @param candidate scrambled candidate
     * @return {@code true} if both contain the exact same multiset of characters
     */
    public boolean hasSameCharacters(String original, String candidate) {
        if (original == null || candidate == null || original.length() != candidate.length()) {
            return false;
        }
        char[] a = original.toUpperCase().toCharArray();
        char[] b = candidate.toUpperCase().toCharArray();
        Arrays.sort(a);
        Arrays.sort(b);
        return Arrays.equals(a, b);
    }

    /**
     * Checks whether the word has at least two distinct characters (case-insensitive).
     */
    boolean canBeMeaningfullyScrambled(String word) {
        if (word.length() <= 1) {
            return false;
        }
        char first = Character.toUpperCase(word.charAt(0));
        for (int i = 1; i < word.length(); i++) {
            if (Character.toUpperCase(word.charAt(i)) != first) {
                return true;
            }
        }
        return false;
    }

    /**
     * In-place unbiased Fisher-Yates shuffle on a character array.
     * Iterates backwards from the last index and swaps each element with a random
     * index in {@code [0, i]}.
     */
    private void fisherYatesShuffle(char[] chars) {
        for (int i = chars.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            char temp = chars[i];
            chars[i] = chars[j];
            chars[j] = temp;
        }
    }

    /**
     * Guarantees a different arrangement by swapping the first pair of non-equal characters.
     */
    private void forceDifferentArrangement(char[] chars, String original) {
        for (int i = 0; i < chars.length; i++) {
            for (int j = i + 1; j < chars.length; j++) {
                if (Character.toUpperCase(chars[i]) != Character.toUpperCase(chars[j])) {
                    char temp = chars[i];
                    chars[i] = chars[j];
                    chars[j] = temp;
                    if (!new String(chars).equalsIgnoreCase(original)) {
                        return;
                    }
                    // Undo if somehow still equal (cannot happen if chars currently == original)
                    chars[j] = chars[i];
                    chars[i] = temp;
                }
            }
        }
    }
}
