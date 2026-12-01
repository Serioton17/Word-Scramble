package com.wordscramble.game;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.HighScoreEntry;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.persistence.FileManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link FileManager} local CSV &amp; properties persistence (Milestone 10).
 */
class FileManagerTest {

    @TempDir
    Path tempDir;

    @Test
    void createsMissingScoreFileGracefullyAndReturnsEmptyList() {
        Path scoresFile = tempDir.resolve("nested/scores.csv");
        Path settingsFile = tempDir.resolve("nested/settings.properties");
        FileManager fileManager = new FileManager(scoresFile, settingsFile, 10);

        List<HighScoreEntry> entries = fileManager.loadHighScores();
        assertTrue(entries.isEmpty());
        assertTrue(Files.exists(scoresFile), "Missing score file should be created automatically.");
    }

    @Test
    void savesSortsDescendingAndCapsAtTopTen() {
        Path scoresFile = tempDir.resolve("scores.csv");
        Path settingsFile = tempDir.resolve("settings.properties");
        FileManager fileManager = new FileManager(scoresFile, settingsFile, 10);

        for (int i = 1; i <= 14; i++) {
            fileManager.saveHighScore(new HighScoreEntry(
                    "Player" + i,
                    i * 100,
                    Difficulty.EASY,
                    "2026-11-29 10:00",
                    i % 10,
                    80.0
            ));
        }

        List<HighScoreEntry> loaded = fileManager.loadHighScores();
        assertEquals(10, loaded.size());
        assertEquals(1400, loaded.get(0).getScore());
        assertEquals(500, loaded.get(9).getScore());
        assertEquals(1400, fileManager.getBestSavedScore());
    }

    @Test
    void skipsCorruptedCsvRowsWithoutCrashing() throws IOException {
        Path scoresFile = tempDir.resolve("scores.csv");
        Path settingsFile = tempDir.resolve("settings.properties");
        String corruptedContent = String.join("\n",
                "player_name,score,difficulty,date,correct_answers,accuracy",
                "Alice,950,EASY,2026-11-29 11:00,8,80.0",
                "BAD_ROW_MISSING_COLUMNS",
                "Bob,NOT_A_NUMBER,EASY,2026-11-29 11:05,5,50.0",
                "Charlie,700,UNKNOWN_DIFF,2026-11-29 11:10,6,60.0",
                "Dana,1100,MEDIUM,2026-11-29 11:15,9,90.0"
        );
        Files.writeString(scoresFile, corruptedContent, StandardCharsets.UTF_8);

        FileManager fileManager = new FileManager(scoresFile, settingsFile, 10);
        List<HighScoreEntry> entries = fileManager.loadHighScores();

        assertEquals(2, entries.size());
        assertEquals("Dana", entries.get(0).getPlayerName());
        assertEquals("Alice", entries.get(1).getPlayerName());

        fileManager.clearHighScores();
        assertTrue(fileManager.loadHighScores().isEmpty());
    }

    @Test
    void savesAndLoadsSettingsConfigRoundTrip() {
        Path scoresFile = tempDir.resolve("scores.csv");
        Path settingsFile = tempDir.resolve("settings.properties");
        FileManager fileManager = new FileManager(scoresFile, settingsFile, 10);

        GameConfig originalConfig = new GameConfig();
        originalConfig.setDifficulty(Difficulty.HARD);
        originalConfig.setTotalRounds(15);
        originalConfig.setSelectedCategory(WordCategory.PROGRAMMING);
        originalConfig.setComboEnabled(false);
        originalConfig.setAutoSaveHighScore(false);

        Player originalPlayer = new Player("Aarav");
        fileManager.saveConfig(originalConfig, originalPlayer);

        GameConfig reloadedConfig = new GameConfig();
        Player reloadedPlayer = new Player();
        fileManager.loadConfig(reloadedConfig, reloadedPlayer);

        assertEquals("Aarav", reloadedPlayer.getName());
        assertEquals(Difficulty.HARD, reloadedConfig.getDifficulty());
        assertEquals(15, reloadedConfig.getTotalRounds());
        assertEquals(WordCategory.PROGRAMMING, reloadedConfig.getSelectedCategory());
        assertFalse(reloadedConfig.isComboEnabled());
        assertFalse(reloadedConfig.isAutoSaveHighScore());
    }
}
