package com.wordscramble.game.service;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.Word;
import com.wordscramble.game.model.WordCategory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Manages the game's word bank, category/difficulty filtering,
 * and non-repeating random word selection within a single game session.
 */
public class WordService {

    private final List<Word> wordBank;
    private final Set<Word> usedWords;
    private final Random random;

    /**
     * Creates a {@code WordService} backed by the default built-in offline word bank.
     */
    public WordService() {
        this(WordService::createDefaultWordBank, new Random());
    }

    /**
     * Creates a {@code WordService} with a custom {@link WordProvider}.
     * Useful for future JSON/CSV loaders and unit testing.
     *
     * @param wordProvider source of words
     */
    public WordService(WordProvider wordProvider) {
        this(wordProvider, new Random());
    }

    /**
     * Creates a {@code WordService} with an explicit {@link WordProvider} and {@link Random}
     * (enabling deterministic unit tests).
     *
     * @param wordProvider source of words
     * @param random       random generator
     */
    public WordService(WordProvider wordProvider, Random random) {
        Objects.requireNonNull(wordProvider, "WordProvider must not be null.");
        this.random = Objects.requireNonNull(random, "Random must not be null.");

        List<Word> loaded = wordProvider.loadWords();
        if (loaded == null || loaded.isEmpty()) {
            throw new IllegalStateException("Word bank must contain at least one word.");
        }
        this.wordBank = Collections.unmodifiableList(new ArrayList<>(loaded));
        this.usedWords = new HashSet<>();
    }

    /**
     * Returns an unmodifiable view of all words loaded in the word bank.
     */
    public List<Word> getAllWords() {
        return wordBank;
    }

    /**
     * Filters words by category. Passing {@code null} returns all words.
     *
     * @param category target category or {@code null} for all categories
     * @return matching words
     */
    public List<Word> getWordsByCategory(WordCategory category) {
        if (category == null) {
            return wordBank;
        }
        return wordBank.stream()
                .filter(word -> word.getCategory() == category)
                .collect(Collectors.toList());
    }

    /**
     * Filters words by category and difficulty. Null arguments act as wildcards.
     *
     * @param category   target category or {@code null}
     * @param difficulty target difficulty or {@code null}
     * @return matching words
     */
    public List<Word> getWords(WordCategory category, Difficulty difficulty) {
        return wordBank.stream()
                .filter(word -> category == null || word.getCategory() == category)
                .filter(word -> difficulty == null || word.getDifficulty() == difficulty)
                .collect(Collectors.toList());
    }

    /**
     * Selects a random unused word matching the given category and difficulty.
     *
     * <p>If no unused words match both filters, it first falls back to unused words
     * in the same category (any difficulty), then any unused word in the bank,
     * and finally resets the matching used pool only if the entire pool is exhausted.</p>
     *
     * @param category   preferred category, or {@code null} for any category
     * @param difficulty preferred difficulty, or {@code null} for any difficulty
     * @return randomly chosen {@link Word}
     */
    public synchronized Word selectRandomWord(WordCategory category, Difficulty difficulty) {
        List<Word> candidates = getUnusedMatching(category, difficulty);

        // Fallback 1: same category, any difficulty (still avoiding repeats)
        if (candidates.isEmpty() && difficulty != null) {
            candidates = getUnusedMatching(category, null);
        }

        // Fallback 2: all words in the requested category/difficulty exhausted -> allow reuse within pool
        if (candidates.isEmpty()) {
            List<Word> pool = getWords(category, difficulty);
            if (pool.isEmpty()) {
                pool = getWordsByCategory(category);
            }
            if (pool.isEmpty()) {
                pool = wordBank;
            }
            usedWords.removeAll(pool);
            candidates = pool;
        }

        Word chosen = candidates.get(random.nextInt(candidates.size()));
        usedWords.add(chosen);
        return chosen;
    }

    private List<Word> getUnusedMatching(WordCategory category, Difficulty difficulty) {
        return getWords(category, difficulty).stream()
                .filter(word -> !usedWords.contains(word))
                .collect(Collectors.toList());
    }

    /**
     * Clears the set of words already used in the current game session.
     * Must be called when starting or restarting a game.
     */
    public synchronized void resetUsedWords() {
        usedWords.clear();
    }

    /**
     * @return number of words already drawn in the current game session
     */
    public synchronized int getUsedWordCount() {
        return usedWords.size();
    }

    /**
     * @return total number of words in the word bank
     */
    public int getTotalWordCount() {
        return wordBank.size();
    }

    /**
     * Builds the default offline word bank spanning all six categories.
     */
    public static List<Word> createDefaultWordBank() {
        List<Word> words = new ArrayList<>();

        // 1. Technology (Easy focus + Medium/Hard for extensibility)
        addWords(words, WordCategory.TECHNOLOGY, Difficulty.EASY,
                "MOUSE", "SCREEN", "LAPTOP", "ROUTER", "SERVER", "PIXEL",
                "CLOUD", "TABLET", "CAMERA", "MODEM", "SIGNAL", "CABLE");
        addWords(words, WordCategory.TECHNOLOGY, Difficulty.MEDIUM,
                "KEYBOARD", "FIREWALL", "DATABASE", "WIRELESS");
        addWords(words, WordCategory.TECHNOLOGY, Difficulty.HARD,
                "PROCESSOR", "ENCRYPTION");

        // 2. Programming
        addWords(words, WordCategory.PROGRAMMING, Difficulty.EASY,
                "JAVA", "CLASS", "LOOP", "ARRAY", "STACK", "QUEUE",
                "METHOD", "STRING", "OBJECT", "DEBUG", "TOKEN", "MAVEN");
        addWords(words, WordCategory.PROGRAMMING, Difficulty.MEDIUM,
                "THREAD", "BOOLEAN", "PACKAGE", "COMPILE");
        addWords(words, WordCategory.PROGRAMMING, Difficulty.HARD,
                "INTERFACE", "ALGORITHM");

        // 3. Science
        addWords(words, WordCategory.SCIENCE, Difficulty.EASY,
                "ATOM", "ENERGY", "ORBIT", "MAGNET", "PLANT", "CELL",
                "FORCE", "LIGHT", "WATER", "SOLAR", "PROTON", "EARTH");
        addWords(words, WordCategory.SCIENCE, Difficulty.MEDIUM,
                "GRAVITY", "NEUTRON", "ECLIPSE", "MOLECULE");
        addWords(words, WordCategory.SCIENCE, Difficulty.HARD,
                "CATALYST", "SPECTRUM");

        // 4. Animals
        addWords(words, WordCategory.ANIMALS, Difficulty.EASY,
                "TIGER", "PANDA", "EAGLE", "WHALE", "ZEBRA", "SHARK",
                "OTTER", "KOALA", "CAMEL", "HORSE", "FOX", "OWL");
        addWords(words, WordCategory.ANIMALS, Difficulty.MEDIUM,
                "DOLPHIN", "PENGUIN", "CHEETAH", "GIRAFFE");
        addWords(words, WordCategory.ANIMALS, Difficulty.HARD,
                "CHAMELEON", "FLAMINGO");

        // 5. Geography
        addWords(words, WordCategory.GEOGRAPHY, Difficulty.EASY,
                "RIVER", "OCEAN", "ISLAND", "DESERT", "FOREST", "VALLEY",
                "COAST", "MOUNT", "DELTA", "PLAIN", "CANYON", "GLACIER");
        addWords(words, WordCategory.GEOGRAPHY, Difficulty.MEDIUM,
                "VOLCANO", "PLATEAU", "COMPASS", "EQUATOR");
        addWords(words, WordCategory.GEOGRAPHY, Difficulty.HARD,
                "PENINSULA", "CONTINENT");

        // 6. General Knowledge
        addWords(words, WordCategory.GENERAL_KNOWLEDGE, Difficulty.EASY,
                "PUZZLE", "CLOCK", "BRIDGE", "MUSIC", "CASTLE", "PLANET",
                "GARDEN", "LANTERN", "MIRROR", "TICKET", "ANCHOR", "CROWN");
        addWords(words, WordCategory.GENERAL_KNOWLEDGE, Difficulty.MEDIUM,
                "LIBRARY", "PYRAMID", "JOURNEY", "FESTIVAL");
        addWords(words, WordCategory.GENERAL_KNOWLEDGE, Difficulty.HARD,
                "CHRONICLE", "LABYRINTH");

        return words;
    }

    private static void addWords(List<Word> target, WordCategory category, Difficulty difficulty, String... rawWords) {
        for (String raw : rawWords) {
            target.add(new Word(raw, category, difficulty));
        }
    }
}
