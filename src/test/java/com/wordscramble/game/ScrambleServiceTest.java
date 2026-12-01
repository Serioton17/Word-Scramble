package com.wordscramble.game;

import com.wordscramble.game.model.Word;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.service.AnswerValidationService;
import com.wordscramble.game.service.AnswerValidationService.ValidationResult;
import com.wordscramble.game.service.AnswerValidationService.ValidationStatus;
import com.wordscramble.game.service.ScrambleService;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ScrambleService} and {@link AnswerValidationService} (Milestone 3).
 */
class ScrambleServiceTest {

    private final ScrambleService scrambleService = new ScrambleService(new Random(12345));
    private final AnswerValidationService validationService = new AnswerValidationService();

    @Test
    void scrambleProducesDifferentWordWithSameCharacters() {
        Word word = new Word("SCRAMBLE", WordCategory.GENERAL_KNOWLEDGE);
        String scrambled = scrambleService.scramble(word);

        assertNotEquals(word.getOriginalWord(), scrambled);
        assertEquals(word.getLength(), scrambled.length());
        assertTrue(scrambleService.hasSameCharacters(word.getOriginalWord(), scrambled));
        // Original Word model must remain untouched
        assertEquals("SCRAMBLE", word.getOriginalWord());
    }

    @Test
    void scrambleHandlesRepeatedCharactersCorrectly() {
        String[] wordsWithRepeats = {"BOOK", "COFFEE", "BANANA", "BALLOON", "SUCCESS"};
        for (String original : wordsWithRepeats) {
            for (int i = 0; i < 20; i++) {
                String scrambled = scrambleService.scramble(original);
                assertNotEquals(original, scrambled, "Expected different arrangement for " + original);
                assertTrue(scrambleService.hasSameCharacters(original, scrambled));
            }
        }
    }

    @Test
    void scrambleHandlesTwoLetterWordWithoutInfiniteLoop() {
        for (int i = 0; i < 50; i++) {
            String scrambled = scrambleService.scramble("GO");
            assertEquals("OG", scrambled);
        }
    }

    @Test
    void scrambleHandlesSingleAndIdenticalCharacterEdgeCasesSafely() {
        assertEquals("A", scrambleService.scramble("A"));
        assertEquals("AAA", scrambleService.scramble("AAA"));
        assertEquals("ZZ", scrambleService.scramble("ZZ"));
    }

    @Test
    void scrambleRejectsNullOrBlankInput() {
        assertThrows(IllegalArgumentException.class, () -> scrambleService.scramble((String) null));
        assertThrows(IllegalArgumentException.class, () -> scrambleService.scramble("   "));
    }

    @Test
    void answerValidationTrimsSpacesAndComparesCaseInsensitively() {
        Word target = new Word("JAVA", WordCategory.PROGRAMMING);

        ValidationResult exact = validationService.validateAnswer("JAVA", target);
        assertEquals(ValidationStatus.CORRECT, exact.getStatus());
        assertTrue(exact.isCorrect());

        ValidationResult paddedAndLower = validationService.validateAnswer("   jAvA   ", target);
        assertEquals(ValidationStatus.CORRECT, paddedAndLower.getStatus());
        assertEquals("jAvA", paddedAndLower.getNormalizedInput());
    }

    @Test
    void answerValidationRejectsEmptyOrBlankInputs() {
        Word target = new Word("ORBIT", WordCategory.SCIENCE);

        ValidationResult nullResult = validationService.validateAnswer(null, target);
        assertEquals(ValidationStatus.EMPTY, nullResult.getStatus());
        assertTrue(nullResult.isEmpty());

        ValidationResult spacesResult = validationService.validateAnswer("    ", target);
        assertEquals(ValidationStatus.EMPTY, spacesResult.getStatus());
        assertTrue(spacesResult.isEmpty());
    }

    @Test
    void answerValidationFlagsIncorrectGuesses() {
        Word target = new Word("TIGER", WordCategory.ANIMALS);
        ValidationResult wrong = validationService.validateAnswer("LION", target);

        assertEquals(ValidationStatus.INCORRECT, wrong.getStatus());
        assertFalse(wrong.isCorrect());
        assertFalse(wrong.isEmpty());
    }
}
