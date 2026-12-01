package com.wordscramble.game;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.service.ScoreService;
import com.wordscramble.game.service.ScoreService.ScoreBreakdown;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ScoreService} (Milestone 4).
 */
class ScoreServiceTest {

    @Test
    void calculatesExactScoringFormulaWithMultiplierAndTimeBonus() {
        GameConfig config = new GameConfig();
        config.setDifficulty(Difficulty.MEDIUM); // multiplier = 2
        config.setComboEnabled(false);

        ScoreService scoreService = new ScoreService(config);
        // Formula: (100 + 8 * 5) * 2 = 280
        ScoreBreakdown breakdown = scoreService.recordCorrectAnswer(1, 8, 4000, 0);

        assertTrue(breakdown.isApplied());
        assertEquals(100, breakdown.getBasePoints());
        assertEquals(40, breakdown.getTimeBonus());
        assertEquals(2, breakdown.getMultiplier());
        assertEquals(280, breakdown.getFinalPoints());
        assertEquals(280, scoreService.getCurrentScore());
    }

    @Test
    void defaultEasyModeCalculatesExpectedPoints() {
        GameConfig config = new GameConfig(); // Easy: multiplier = 1
        ScoreService scoreService = new ScoreService(config);

        // First correct answer (no combo yet): (100 + 10 * 5) * 1 = 150
        ScoreBreakdown first = scoreService.recordCorrectAnswer(1, 10, 5000, 0);
        assertEquals(150, first.getFinalPoints());

        // Second consecutive correct answer triggers combo (+20): (100 + 5 * 5) * 1 + 20 = 145
        ScoreBreakdown second = scoreService.recordCorrectAnswer(2, 5, 10000, 0);
        assertEquals(20, second.getComboBonus());
        assertEquals(145, second.getFinalPoints());
        assertEquals(295, scoreService.getCurrentScore());

        GameStats stats = scoreService.getStatsSnapshot();
        assertEquals(2, stats.getCorrectAnswers());
        assertEquals(2, stats.getCurrentStreak());
        assertEquals(2, stats.getBestStreak());
        assertEquals(100.0, stats.getAccuracyPercentage(), 0.01);
        assertEquals(7.5, stats.getAverageResponseTimeSeconds(), 0.01);
    }

    @Test
    void hintPenaltyReducesRoundPointsWithoutGoingNegative() {
        GameConfig config = new GameConfig(); // hintPenalty = 25
        config.setComboEnabled(false);
        ScoreService scoreService = new ScoreService(config);

        // (100 + 4 * 5) * 1 - 25 = 95
        ScoreBreakdown oneHint = scoreService.recordCorrectAnswer(1, 4, 11000, 1);
        assertEquals(25, oneHint.getHintPenalty());
        assertEquals(95, oneHint.getFinalPoints());

        // Excessive hints clamp at 0 instead of negative points
        ScoreBreakdown manyHints = scoreService.recordCorrectAnswer(2, 0, 15000, 10);
        assertEquals(0, manyHints.getFinalPoints());
    }

    @Test
    void preventsDuplicateScoringForSameRound() {
        GameConfig config = new GameConfig();
        ScoreService scoreService = new ScoreService(config);

        ScoreBreakdown first = scoreService.recordCorrectAnswer(1, 10, 5000, 0);
        assertTrue(first.isApplied());
        int scoreAfterFirst = scoreService.getCurrentScore();

        // Duplicate submission or late timeout on same round must be ignored
        ScoreBreakdown duplicateSubmit = scoreService.recordCorrectAnswer(1, 10, 5000, 0);
        assertFalse(duplicateSubmit.isApplied());
        assertEquals(0, duplicateSubmit.getFinalPoints());
        assertFalse(scoreService.recordTimeout(1, 15000));
        assertFalse(scoreService.recordSkip(1));

        assertEquals(scoreAfterFirst, scoreService.getCurrentScore());
        assertEquals(1, scoreService.getStatsSnapshot().getTotalRoundsCompleted());
    }

    @Test
    void skipAndTimeoutResetStreakAndRecordStats() {
        GameConfig config = new GameConfig();
        ScoreService scoreService = new ScoreService(config);

        scoreService.recordCorrectAnswer(1, 10, 5000, 0);
        assertEquals(1, scoreService.getStatsSnapshot().getCurrentStreak());

        assertTrue(scoreService.recordSkip(2));
        assertEquals(0, scoreService.getStatsSnapshot().getCurrentStreak());
        assertEquals(1, scoreService.getStatsSnapshot().getSkippedWords());

        scoreService.recordCorrectAnswer(3, 8, 7000, 0);
        assertTrue(scoreService.recordTimeout(4, 15000));

        GameStats stats = scoreService.getStatsSnapshot();
        assertEquals(2, stats.getCorrectAnswers());
        assertEquals(1, stats.getIncorrectAnswers());
        assertEquals(1, stats.getSkippedWords());
        assertEquals(0, stats.getCurrentStreak());
        assertEquals(1, stats.getBestStreak());
        assertEquals(50.0, stats.getAccuracyPercentage(), 0.01);
    }

    @Test
    void resetClearsScoreStatsAndCompletedRoundLocks() {
        GameConfig config = new GameConfig();
        ScoreService scoreService = new ScoreService(config);

        scoreService.recordCorrectAnswer(1, 10, 5000, 0);
        assertTrue(scoreService.getCurrentScore() > 0);

        scoreService.reset();
        assertEquals(0, scoreService.getCurrentScore());
        assertFalse(scoreService.isRoundCompleted(1));
        assertEquals(0, scoreService.getStatsSnapshot().getTotalRoundsCompleted());
    }
}
