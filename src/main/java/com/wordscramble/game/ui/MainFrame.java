package com.wordscramble.game.ui;

import com.wordscramble.game.controller.GameController;
import com.wordscramble.game.controller.GameController.GameEventListener;
import com.wordscramble.game.controller.GameController.RoundOutcome;
import com.wordscramble.game.controller.GameController.RoundSnapshot;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.GameState;
import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.model.HighScoreEntry;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.persistence.FileManager;
import com.wordscramble.game.util.Constants;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Top-level Swing window managing screen transitions via {@link CardLayout},
 * local high-score/settings persistence via {@link FileManager}, and
 * EDT-safe event bridging to {@link GameController}.
 */
public class MainFrame extends JFrame implements GameEventListener {

    public static final String SCREEN_HOME = "HOME";
    public static final String SCREEN_GAME = "GAME";
    public static final String SCREEN_PAUSE = "PAUSE";
    public static final String SCREEN_RESULT = "RESULT";
    public static final String SCREEN_HOW_TO_PLAY = "HOW_TO_PLAY";
    public static final String SCREEN_SETTINGS = "SETTINGS";
    public static final String SCREEN_HIGH_SCORES = "HIGH_SCORES";

    private final GameConfig config;
    private final Player player;
    private final GameController controller;
    private final FileManager fileManager;

    private final CardLayout cardLayout;
    private final JPanel cardContainer;

    private final HomePanel homePanel;
    private final GamePanel gamePanel;
    private final PausePanel pausePanel;
    private final ResultPanel resultPanel;
    private final HowToPlayPanel howToPlayPanel;
    private final SettingsPanel settingsPanel;
    private final HighScorePanel highScorePanel;

    public MainFrame(GameConfig config, Player player, GameController controller, FileManager fileManager) {
        super(Constants.APP_NAME + " - " + Constants.APP_SUBTITLE);
        this.config = Objects.requireNonNull(config, "GameConfig must not be null.");
        this.player = Objects.requireNonNull(player, "Player must not be null.");
        this.controller = Objects.requireNonNull(controller, "GameController must not be null.");
        this.fileManager = Objects.requireNonNull(fileManager, "FileManager must not be null.");

        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(Constants.MIN_WINDOW_WIDTH, Constants.MIN_WINDOW_HEIGHT));
        setSize(Constants.WINDOW_WIDTH, Constants.WINDOW_HEIGHT);
        setLocationRelativeTo(null);

        this.cardLayout = new CardLayout();
        this.cardContainer = new JPanel(cardLayout);

        this.homePanel = new HomePanel(
                controller::startGame,
                () -> showScreen(SCREEN_HOW_TO_PLAY),
                this::openHighScoresScreen,
                this::openSettingsScreen,
                this::handleExit
        );

        this.gamePanel = new GamePanel(
                controller::submitAnswer,
                controller::requestHint,
                controller::skipWord,
                controller::pauseGame,
                controller::restartGame
        );

        this.pausePanel = new PausePanel(
                controller::resumeGame,
                controller::restartGame,
                controller::returnToMenu
        );

        this.resultPanel = new ResultPanel(
                controller::restartGame,
                controller::returnToMenu
        );

        this.howToPlayPanel = new HowToPlayPanel(
                () -> showScreen(SCREEN_HOME),
                controller::startGame
        );

        this.settingsPanel = new SettingsPanel(
                config,
                player,
                () -> showScreen(SCREEN_HOME)
        );
        this.settingsPanel.setOnSettingsSaved(() -> {
            fileManager.saveConfig(config, player);
            refreshHomeSummary();
        });

        this.highScorePanel = new HighScorePanel(() -> showScreen(SCREEN_HOME));
        this.highScorePanel.setOnClearRequested(this::handleClearHighScores);

        cardContainer.add(homePanel, SCREEN_HOME);
        cardContainer.add(gamePanel, SCREEN_GAME);
        cardContainer.add(pausePanel, SCREEN_PAUSE);
        cardContainer.add(resultPanel, SCREEN_RESULT);
        cardContainer.add(howToPlayPanel, SCREEN_HOW_TO_PLAY);
        cardContainer.add(settingsPanel, SCREEN_SETTINGS);
        cardContainer.add(highScorePanel, SCREEN_HIGH_SCORES);

        setContentPane(cardContainer);
        registerKeyboardShortcuts();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                handleExit();
            }
        });

        this.controller.setEventListener(this);
        this.controller.setGameOverSaver((p, cfg, stats) ->
                fileManager.saveHighScore(HighScoreEntry.createNow(
                        p.getName(),
                        stats.getCurrentScore(),
                        cfg.getDifficulty(),
                        stats.getCorrectAnswers(),
                        stats.getAccuracyPercentage()
                ))
        );

        refreshHomeSummary();
        showScreen(SCREEN_HOME);
    }

    public void showScreen(String screenName) {
        cardLayout.show(cardContainer, screenName);
        if (SCREEN_GAME.equals(screenName)) {
            gamePanel.focusAnswerInput();
        }
    }

    public void refreshHomeSummary() {
        homePanel.updatePlayerSummary(
                player.getName(),
                player.getBestScore(),
                config.getDifficulty().getDisplayName()
        );
    }

    public void refreshHighScoresTable() {
        List<HighScoreEntry> entries = fileManager.loadHighScores();
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            HighScoreEntry entry = entries.get(i);
            rows.add(new String[]{
                    "#" + (i + 1),
                    entry.getPlayerName(),
                    String.valueOf(entry.getScore()),
                    entry.getDifficulty().getDisplayName(),
                    String.valueOf(entry.getCorrectAnswers()),
                    String.format(Locale.ROOT, "%.1f%%", entry.getAccuracyPercentage()),
                    entry.getDate()
            });
        }
        highScorePanel.setRows(rows);
    }

    public HomePanel getHomePanel() {
        return homePanel;
    }

    public GamePanel getGamePanel() {
        return gamePanel;
    }

    public PausePanel getPausePanel() {
        return pausePanel;
    }

    public ResultPanel getResultPanel() {
        return resultPanel;
    }

    public SettingsPanel getSettingsPanel() {
        return settingsPanel;
    }

    public HighScorePanel getHighScorePanel() {
        return highScorePanel;
    }

    @Override
    public void onStateChanged(GameState newState) {
        ensureEdt();
        switch (newState) {
            case MENU -> {
                refreshHomeSummary();
                showScreen(SCREEN_HOME);
            }
            case PLAYING -> {
                gamePanel.updateTimer(
                        controller.getRemainingSeconds(),
                        controller.getRemainingMillis(),
                        TimeUnit.SECONDS.toMillis(config.getTimePerRoundSeconds())
                );
                gamePanel.setRoundControlsEnabled(true);
                showScreen(SCREEN_GAME);
            }
            case PAUSED -> {
                pausePanel.updatePausedContext(
                        controller.getCurrentRound(),
                        config.getTotalRounds(),
                        controller.getScoreService().getCurrentScore(),
                        controller.getRemainingSeconds()
                );
                showScreen(SCREEN_PAUSE);
            }
            case ROUND_COMPLETED -> gamePanel.setRoundControlsEnabled(false);
            case GAME_OVER -> showScreen(SCREEN_RESULT);
            case READY -> {
                // Transition state before Round 1 starts
            }
        }
    }

    @Override
    public void onRoundStarted(RoundSnapshot round) {
        ensureEdt();
        gamePanel.displayRound(
                round.getRoundNumber(),
                round.getTotalRounds(),
                round.getScrambledWord(),
                round.getWordLength(),
                round.getDurationSeconds(),
                round.getCurrentScore(),
                round.getCurrentStreak(),
                config.getHintPenalty()
        );
        showScreen(SCREEN_GAME);
    }

    @Override
    public void onTimerTick(int remainingSeconds, long remainingMillis, long totalDurationMillis, int roundNumber) {
        ensureEdt();
        if (roundNumber == controller.getCurrentRound()
                && controller.getGameState() == GameState.PLAYING) {
            gamePanel.updateTimer(remainingSeconds, remainingMillis, totalDurationMillis);
        }
    }

    @Override
    public void onFeedback(String message, boolean positive) {
        ensureEdt();
        gamePanel.setFeedback(
                message,
                positive ? Constants.COLOR_SUCCESS : Constants.COLOR_SUBTLE_SURFACE
        );
        gamePanel.focusAnswerInput();
    }

    @Override
    public void onHintUpdated(String hintText, int hintsUsedThisRound) {
        ensureEdt();
        gamePanel.updateHintText(hintText);
        gamePanel.setFeedback(
                "Hint #" + hintsUsedThisRound + " revealed (-" + config.getHintPenalty() + " pts penalty).",
                Constants.COLOR_HIGHLIGHT
        );
        gamePanel.focusAnswerInput();
    }

    @Override
    public void onRoundCompleted(RoundOutcome outcome) {
        ensureEdt();
        gamePanel.setRoundControlsEnabled(false);
        gamePanel.updateScoreDisplay(
                outcome.getStatsSnapshot().getCurrentScore(),
                outcome.getStatsSnapshot().getCurrentStreak()
        );

        switch (outcome.getOutcomeType()) {
            case SOLVED -> {
                int pts = outcome.getScoreBreakdown() != null
                        ? outcome.getScoreBreakdown().getFinalPoints()
                        : 0;
                gamePanel.setFeedback(
                        "Correct! \"" + outcome.getOriginalWord() + "\"  (+" + pts + " pts)",
                        Constants.COLOR_SUCCESS
                );
            }
            case TIMEOUT -> gamePanel.setFeedback(
                    "Time's up! The word was: " + outcome.getOriginalWord(),
                    Constants.COLOR_PRIMARY
            );
            case SKIPPED -> gamePanel.setFeedback(
                    "Skipped! The word was: " + outcome.getOriginalWord(),
                    Constants.COLOR_WARNING
            );
        }
    }

    @Override
    public void onGameOver(GameStats finalStats, int bestScore, boolean isNewBest) {
        ensureEdt();
        resultPanel.displayResults(finalStats, bestScore, isNewBest);
        refreshHomeSummary();
        showScreen(SCREEN_RESULT);
    }

    private void registerKeyboardShortcuts() {
        cardContainer.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "togglePause");
        cardContainer.getActionMap().put("togglePause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                GameState state = controller.getGameState();
                if (state == GameState.PLAYING) {
                    controller.pauseGame();
                } else if (state == GameState.PAUSED) {
                    controller.resumeGame();
                }
            }
        });
    }

    private void openHighScoresScreen() {
        refreshHighScoresTable();
        showScreen(SCREEN_HIGH_SCORES);
    }

    private void openSettingsScreen() {
        settingsPanel.loadFromConfig();
        showScreen(SCREEN_SETTINGS);
    }

    private void handleClearHighScores() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Clear all locally saved high scores?",
                "Clear High Scores",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            fileManager.clearHighScores();
            player.setBestScore(0);
            refreshHighScoresTable();
            refreshHomeSummary();
        }
    }

    private void handleExit() {
        fileManager.saveConfig(config, player);
        controller.shutdown();
        dispose();
        System.exit(0);
    }

    private void ensureEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Swing UI updates must occur on the Event Dispatch Thread.");
        }
    }
}
