package com.wordscramble.game.service;

import com.wordscramble.game.model.Word;

import java.util.Objects;

/**
 * Validates player answers independently of Swing UI components.
 *
 * <p>Handles trimming leading/trailing spaces, rejecting blank submissions,
 * and performing case-insensitive comparisons against the target word.</p>
 */
public class AnswerValidationService {

    /**
     * Outcome classification for a submitted answer.
     */
    public enum ValidationStatus {
        EMPTY,
        CORRECT,
        INCORRECT
    }

    /**
     * Immutable validation result returned to controllers and UI feedback banners.
     */
    public static final class ValidationResult {
        private final ValidationStatus status;
        private final String normalizedInput;
        private final String feedbackMessage;

        public ValidationResult(ValidationStatus status, String normalizedInput, String feedbackMessage) {
            this.status = Objects.requireNonNull(status, "Status must not be null.");
            this.normalizedInput = normalizedInput;
            this.feedbackMessage = feedbackMessage;
        }

        public ValidationStatus getStatus() {
            return status;
        }

        public String getNormalizedInput() {
            return normalizedInput;
        }

        public String getFeedbackMessage() {
            return feedbackMessage;
        }

        public boolean isCorrect() {
            return status == ValidationStatus.CORRECT;
        }

        public boolean isEmpty() {
            return status == ValidationStatus.EMPTY;
        }
    }

    /**
     * Validates the player's text input against the active {@link Word}.
     *
     * @param userInput  raw text typed by the player
     * @param targetWord active round word
     * @return structured {@link ValidationResult}
     */
    public ValidationResult validateAnswer(String userInput, Word targetWord) {
        Objects.requireNonNull(targetWord, "Target word must not be null.");
        return validateAnswer(userInput, targetWord.getOriginalWord());
    }

    /**
     * Validates the player's text input against the expected original word string.
     *
     * @param userInput    raw text typed by the player
     * @param originalWord expected unscrambled word
     * @return structured {@link ValidationResult}
     */
    public ValidationResult validateAnswer(String userInput, String originalWord) {
        if (originalWord == null || originalWord.trim().isEmpty()) {
            throw new IllegalArgumentException("Original word must not be null or blank.");
        }

        String trimmedInput = userInput == null ? "" : userInput.trim();
        if (trimmedInput.isEmpty()) {
            return new ValidationResult(
                    ValidationStatus.EMPTY,
                    "",
                    "Please type a word before submitting."
            );
        }

        String expected = originalWord.trim();
        if (trimmedInput.equalsIgnoreCase(expected)) {
            return new ValidationResult(
                    ValidationStatus.CORRECT,
                    trimmedInput,
                    "Correct! Well done."
            );
        }

        return new ValidationResult(
                ValidationStatus.INCORRECT,
                trimmedInput,
                "Not quite! Try again or use a hint."
        );
    }
}
