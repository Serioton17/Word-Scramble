package com.wordscramble.game;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.model.Word;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.service.WordService;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Milestone 2 models and {@link WordService}.
 */
class WordServiceTest {

    @Test
    void defaultWordBankCoversAllCategories() {
        WordService wordService = new WordService();
        for (WordCategory category : WordCategory.values()) {
            List<Word> categoryWords = wordService.getWordsByCategory(category);
            assertFalse(categoryWords.isEmpty(), "Expected words for category: " + category);
        }
    }

    @Test
    void filteringByCategoryAndDifficultyReturnsMatchingWordsOnly() {
        WordService wordService = new WordService();
        List<Word> easyTech = wordService.getWords(WordCategory.TECHNOLOGY, Difficulty.EASY);

        assertFalse(easyTech.isEmpty());
        for (Word word : easyTech) {
            assertEquals(WordCategory.TECHNOLOGY, word.getCategory());
            assertEquals(Difficulty.EASY, word.getDifficulty());
        }
    }

    @Test
    void selectRandomWordAvoidsDuplicatesWithinSingleGame() {
        List<Word> sampleWords = Arrays.asList(
                new Word("JAVA", WordCategory.PROGRAMMING),
                new Word("LOOP", WordCategory.PROGRAMMING),
                new Word("STACK", WordCategory.PROGRAMMING),
                new Word("QUEUE", WordCategory.PROGRAMMING)
        );
        WordService wordService = new WordService(() -> sampleWords, new Random(42));

        Set<Word> drawn = new HashSet<>();
        for (int i = 0; i < sampleWords.size(); i++) {
            Word word = wordService.selectRandomWord(WordCategory.PROGRAMMING, Difficulty.EASY);
            assertTrue(drawn.add(word), "Word should not repeat before pool is exhausted: " + word);
        }
        assertEquals(sampleWords.size(), wordService.getUsedWordCount());
    }

    @Test
    void resetUsedWordsAllowsWordsToBeSelectedAgain() {
        List<Word> sampleWords = Arrays.asList(
                new Word("ATOM", WordCategory.SCIENCE),
                new Word("ORBIT", WordCategory.SCIENCE)
        );
        WordService wordService = new WordService(() -> sampleWords, new Random(7));

        wordService.selectRandomWord(WordCategory.SCIENCE, Difficulty.EASY);
        wordService.selectRandomWord(WordCategory.SCIENCE, Difficulty.EASY);
        assertEquals(2, wordService.getUsedWordCount());

        wordService.resetUsedWords();
        assertEquals(0, wordService.getUsedWordCount());

        Word next = wordService.selectRandomWord(WordCategory.SCIENCE, Difficulty.EASY);
        assertNotNull(next);
        assertEquals(1, wordService.getUsedWordCount());
    }

    @Test
    void wordRejectsNullOrBlankText() {
        assertThrows(IllegalArgumentException.class, () -> new Word("   ", WordCategory.ANIMALS));
        assertThrows(IllegalArgumentException.class, () -> new Word(null, WordCategory.ANIMALS));
    }

    @Test
    void gameConfigAppliesDefaultsAndValidatesInputs() {
        GameConfig config = new GameConfig();
        assertEquals(10, config.getTotalRounds());
        assertEquals(15, config.getTimePerRoundSeconds());
        assertEquals(100, config.getBasePoints());
        assertEquals(5, config.getTimeBonusPerSecond());
        assertEquals(1, config.getDifficultyMultiplier());
        assertEquals(Difficulty.EASY, config.getDifficulty());

        assertThrows(IllegalArgumentException.class, () -> config.setTotalRounds(0));
        assertThrows(IllegalArgumentException.class, () -> config.setTimePerRoundSeconds(-5));
    }

    @Test
    void gameStatsCalculatesAccuracyAndAverageResponseTime() {
        GameStats stats = new GameStats();
        stats.recordCorrectAnswer(4000);
        stats.recordIncorrectAnswer(6000);
        stats.recordSkip();

        assertEquals(3, stats.getTotalRoundsCompleted());
        assertEquals(33.33, stats.getAccuracyPercentage(), 0.05);
        assertEquals(5.0, stats.getAverageResponseTimeSeconds(), 0.01);
    }
}
