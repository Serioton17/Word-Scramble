package com.wordscramble.game.service;

import com.wordscramble.game.model.Word;

import java.util.List;

/**
 * Abstraction for loading words into {@link WordService}.
 *
 * <p>Demonstrates the OOP interface/abstraction principle: the default
 * implementation supplies an offline built-in word bank, and future versions
 * can plug in CSV or JSON file loaders without changing game logic.</p>
 */
public interface WordProvider {

    /**
     * Loads and returns the available collection of words.
     *
     * @return non-null list of {@link Word} entries
     */
    List<Word> loadWords();
}
