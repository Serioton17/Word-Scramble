package com.wordscramble.game.persistence;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.HighScoreEntry;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.util.Constants;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;

/**
 * Handles local offline persistence for Top-10 high scores (CSV)
 * and player configuration ({@code .properties}).
 *
 * <p>All file operations fail safely: missing directories/files are created
 * automatically, and corrupted lines are skipped rather than crashing the game.</p>
 */
public class FileManager {

    private static final String CSV_HEADER = "player_name,score,difficulty,date,correct_answers,accuracy";

    private final Path scoresFilePath;
    private final Path settingsFilePath;
    private final int maxHighScores;

    /**
     * Creates a {@code FileManager} using default paths defined in {@link Constants}.
     */
    public FileManager() {
        this(
                Paths.get(Constants.SCORES_FILE_PATH),
                Paths.get(Constants.SETTINGS_FILE_PATH),
                Constants.MAX_HIGH_SCORES
        );
    }

    /**
     * Creates a {@code FileManager} with custom file paths (useful for unit tests).
     */
    public FileManager(Path scoresFilePath, Path settingsFilePath, int maxHighScores) {
        this.scoresFilePath = Objects.requireNonNull(scoresFilePath, "Scores file path must not be null.");
        this.settingsFilePath = Objects.requireNonNull(settingsFilePath, "Settings file path must not be null.");
        this.maxHighScores = Math.max(1, maxHighScores);
    }

    /**
     * Loads saved high scores sorted from highest to lowest, capped at {@code maxHighScores}.
     * Creates the scores file with a header if it does not yet exist.
     *
     * @return sorted list of valid {@link HighScoreEntry} records
     */
    public synchronized List<HighScoreEntry> loadHighScores() {
        ensureScoreFileExists();
        List<HighScoreEntry> entries = new ArrayList<>();

        try (BufferedReader reader = Files.newBufferedReader(scoresFilePath, StandardCharsets.UTF_8)) {
            String line;
            boolean firstLine = true;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (firstLine && trimmed.equalsIgnoreCase(CSV_HEADER)) {
                    firstLine = false;
                    continue;
                }
                firstLine = false;

                HighScoreEntry parsed = parseCsvLine(trimmed);
                if (parsed != null) {
                    entries.add(parsed);
                }
            }
        } catch (IOException ex) {
            System.err.println("Warning: Could not read high scores file: " + ex.getMessage());
            return Collections.emptyList();
        }

        Collections.sort(entries);
        if (entries.size() > maxHighScores) {
            return new ArrayList<>(entries.subList(0, maxHighScores));
        }
        return entries;
    }

    /**
     * Appends a new score entry, re-sorts, trims to top {@code maxHighScores},
     * and writes the updated leaderboard back to disk.
     *
     * @param newEntry entry to save
     * @return updated top-N sorted list
     */
    public synchronized List<HighScoreEntry> saveHighScore(HighScoreEntry newEntry) {
        Objects.requireNonNull(newEntry, "HighScoreEntry must not be null.");
        List<HighScoreEntry> entries = new ArrayList<>(loadHighScores());
        entries.add(newEntry);
        Collections.sort(entries);

        if (entries.size() > maxHighScores) {
            entries = new ArrayList<>(entries.subList(0, maxHighScores));
        }
        writeScoresToFile(entries);
        return entries;
    }

    /**
     * Removes all saved scores and rewrites an empty CSV header.
     */
    public synchronized void clearHighScores() {
        writeScoresToFile(Collections.emptyList());
    }

    /**
     * Returns the highest stored score, or {@code 0} if none exist.
     */
    public synchronized int getBestSavedScore() {
        List<HighScoreEntry> entries = loadHighScores();
        return entries.isEmpty() ? 0 : entries.get(0).getScore();
    }

    /**
     * Saves player name and {@link GameConfig} preferences to {@code settings.properties}.
     */
    public synchronized void saveConfig(GameConfig config, Player player) {
        Objects.requireNonNull(config, "GameConfig must not be null.");
        Objects.requireNonNull(player, "Player must not be null.");

        Properties props = new Properties();
        props.setProperty("player.name", player.getName());
        props.setProperty("game.difficulty", config.getDifficulty().name());
        props.setProperty("game.totalRounds", String.valueOf(config.getTotalRounds()));
        props.setProperty("game.comboEnabled", String.valueOf(config.isComboEnabled()));
        props.setProperty("game.autoSaveHighScore", String.valueOf(config.isAutoSaveHighScore()));
        if (config.getSelectedCategory() != null) {
            props.setProperty("game.category", config.getSelectedCategory().name());
        } else {
            props.setProperty("game.category", "ALL");
        }

        try {
            ensureParentDirectoryExists(settingsFilePath);
            try (OutputStream out = Files.newOutputStream(settingsFilePath)) {
                props.store(out, "Tangle Game Settings");
            }
        } catch (IOException ex) {
            System.err.println("Warning: Could not save settings file: " + ex.getMessage());
        }
    }

    /**
     * Loads saved settings into {@code config} and {@code player} if the file exists.
     * Invalid or missing values fall back safely to defaults.
     */
    public synchronized void loadConfig(GameConfig config, Player player) {
        Objects.requireNonNull(config, "GameConfig must not be null.");
        Objects.requireNonNull(player, "Player must not be null.");

        if (!Files.exists(settingsFilePath)) {
            return;
        }

        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(settingsFilePath)) {
            props.load(in);
        } catch (IOException | IllegalArgumentException ex) {
            System.err.println("Warning: Could not read settings file; using defaults. " + ex.getMessage());
            return;
        }

        String name = props.getProperty("player.name");
        if (name != null && !name.trim().isEmpty()) {
            player.setName(name);
        }

        String diffRaw = props.getProperty("game.difficulty");
        if (diffRaw != null) {
            try {
                config.setDifficulty(Difficulty.valueOf(diffRaw.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                // Keep default difficulty if corrupted
            }
        }

        String roundsRaw = props.getProperty("game.totalRounds");
        if (roundsRaw != null) {
            try {
                int rounds = Integer.parseInt(roundsRaw.trim());
                if (rounds > 0 && rounds <= 50) {
                    config.setTotalRounds(rounds);
                }
            } catch (NumberFormatException ignored) {
                // Keep default rounds if corrupted
            }
        }

        String comboRaw = props.getProperty("game.comboEnabled");
        if (comboRaw != null) {
            config.setComboEnabled(Boolean.parseBoolean(comboRaw.trim()));
        }

        String autoSaveRaw = props.getProperty("game.autoSaveHighScore");
        if (autoSaveRaw != null) {
            config.setAutoSaveHighScore(Boolean.parseBoolean(autoSaveRaw.trim()));
        }

        String categoryRaw = props.getProperty("game.category");
        if (categoryRaw == null || "ALL".equalsIgnoreCase(categoryRaw.trim())) {
            config.setSelectedCategory(null);
        } else {
            try {
                config.setSelectedCategory(WordCategory.valueOf(categoryRaw.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ignored) {
                config.setSelectedCategory(null);
            }
        }
    }

    private void ensureScoreFileExists() {
        if (Files.exists(scoresFilePath)) {
            return;
        }
        writeScoresToFile(Collections.emptyList());
    }

    private void writeScoresToFile(List<HighScoreEntry> entries) {
        try {
            ensureParentDirectoryExists(scoresFilePath);
            try (BufferedWriter writer = Files.newBufferedWriter(scoresFilePath, StandardCharsets.UTF_8)) {
                writer.write(CSV_HEADER);
                writer.newLine();
                for (HighScoreEntry entry : entries) {
                    writer.write(String.format(
                            Locale.ROOT,
                            "%s,%d,%s,%s,%d,%.1f",
                            entry.getPlayerName(),
                            entry.getScore(),
                            entry.getDifficulty().name(),
                            entry.getDate(),
                            entry.getCorrectAnswers(),
                            entry.getAccuracyPercentage()
                    ));
                    writer.newLine();
                }
            }
        } catch (IOException ex) {
            System.err.println("Warning: Could not write high scores file: " + ex.getMessage());
        }
    }

    private void ensureParentDirectoryExists(Path filePath) throws IOException {
        Path parent = filePath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }

    private HighScoreEntry parseCsvLine(String line) {
        String[] parts = line.split(",");
        if (parts.length < 6) {
            return null;
        }
        try {
            String playerName = parts[0].trim();
            int score = Integer.parseInt(parts[1].trim());
            Difficulty difficulty = Difficulty.valueOf(parts[2].trim().toUpperCase(Locale.ROOT));
            String date = parts[3].trim();
            int correctAnswers = Integer.parseInt(parts[4].trim());
            double accuracy = Double.parseDouble(parts[5].trim());
            return new HighScoreEntry(playerName, score, difficulty, date, correctAnswers, accuracy);
        } catch (RuntimeException ex) {
            // Gracefully skip corrupted CSV rows
            return null;
        }
    }
}
