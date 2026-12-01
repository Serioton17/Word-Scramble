package com.wordscramble.game.ui;

import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalProgressBar;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.util.function.Consumer;

/**
 * Primary gameplay screen displaying round progress, countdown timer,
 * scrambled letter tiles, hint banner, answer input, and game controls.
 */
public class GamePanel extends CanvasPanel {

    private final BrutalPill roundPill;
    private final BrutalPill scorePill;
    private final BrutalPill streakPill;
    private final BrutalPill timerPill;

    private final BrutalProgressBar timerBar;
    private final BrutalProgressBar roundProgressBar;
    private final JLabel progressLabel;

    private final JLabel wordPromptLabel;
    private final JPanel letterTilesPanel;
    private final BrutalPill hintBanner;

    private final JTextField answerField;
    private final BrutalButton submitButton;
    private final BrutalButton hintButton;
    private final BrutalButton skipButton;
    private final BrutalButton pauseButton;
    private final BrutalButton restartButton;

    private final BrutalCard feedbackCard;
    private final JLabel feedbackLabel;

    private int lastRemainingSeconds = Constants.DEFAULT_EASY_TIME_SECONDS;

    public GamePanel(
            Consumer<String> onSubmit,
            Runnable onHint,
            Runnable onSkip,
            Runnable onPause,
            Runnable onRestart) {
        super(new GridBagLayout());

        BrutalCard shell = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 14), 18, 6);
        shell.setPreferredSize(new Dimension(780, 580));

        // 1. Top Status & Timer Bar
        JPanel topSection = new JPanel();
        topSection.setOpaque(false);
        topSection.setLayout(new BoxLayout(topSection, BoxLayout.Y_AXIS));

        JPanel statusRow = new JPanel(new BorderLayout());
        statusRow.setOpaque(false);

        JPanel leftPills = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftPills.setOpaque(false);
        roundPill = new BrutalPill("Round 1 / 10", Constants.COLOR_HIGHLIGHT);
        scorePill = new BrutalPill("Score: 0", Constants.COLOR_ACCENT);
        streakPill = new BrutalPill("Streak: 0", Constants.COLOR_SECONDARY);
        leftPills.add(roundPill);
        leftPills.add(scorePill);
        leftPills.add(streakPill);

        timerPill = new BrutalPill("15s", Constants.COLOR_PRIMARY);
        timerPill.setFont(new Font("SansSerif", Font.BOLD, 16));

        statusRow.add(leftPills, BorderLayout.WEST);
        statusRow.add(timerPill, BorderLayout.EAST);

        // Countdown bar + Round progress indicator
        JPanel barsRow = new JPanel(new BorderLayout(12, 4));
        barsRow.setOpaque(false);
        barsRow.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        timerBar = new BrutalProgressBar();
        timerBar.setFillColor(Constants.COLOR_ACCENT);

        JPanel progressSide = new JPanel(new BorderLayout(6, 0));
        progressSide.setOpaque(false);
        progressSide.setPreferredSize(new Dimension(210, 22));
        progressLabel = new JLabel("Progress 1/10");
        progressLabel.setFont(NeoBrutalStyle.FONT_PILL);
        progressLabel.setForeground(Constants.COLOR_TEXT_SECONDARY);
        roundProgressBar = new BrutalProgressBar();
        roundProgressBar.setPreferredSize(new Dimension(110, 18));
        roundProgressBar.setFillColor(Constants.COLOR_SECONDARY);
        progressSide.add(progressLabel, BorderLayout.WEST);
        progressSide.add(roundProgressBar, BorderLayout.CENTER);

        barsRow.add(timerBar, BorderLayout.CENTER);
        barsRow.add(progressSide, BorderLayout.EAST);

        topSection.add(statusRow);
        topSection.add(barsRow);

        // 2. Center Word & Tiles Card
        BrutalCard wordCard = new BrutalCard(Constants.COLOR_BACKGROUND, new BorderLayout(0, 12), 14, 4);

        wordPromptLabel = new JLabel("Unscramble this 6-letter word:", SwingConstants.CENTER);
        wordPromptLabel.setFont(NeoBrutalStyle.FONT_SUBHEADING);
        wordPromptLabel.setForeground(Constants.COLOR_TEXT_SECONDARY);

        letterTilesPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        letterTilesPanel.setOpaque(false);

        hintBanner = new BrutalPill("Need a clue? Press Hint (-25 pts)", Constants.COLOR_SURFACE);
        JPanel hintRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        hintRow.setOpaque(false);
        hintRow.add(hintBanner);

        wordCard.add(wordPromptLabel, BorderLayout.NORTH);
        wordCard.add(letterTilesPanel, BorderLayout.CENTER);
        wordCard.add(hintRow, BorderLayout.SOUTH);

        // 3. Input, Controls & Feedback Footer
        JPanel bottomSection = new JPanel();
        bottomSection.setOpaque(false);
        bottomSection.setLayout(new BoxLayout(bottomSection, BoxLayout.Y_AXIS));

        JPanel inputRow = new JPanel(new BorderLayout(10, 0));
        inputRow.setOpaque(false);

        answerField = new JTextField();
        answerField.setFont(new Font("SansSerif", Font.BOLD, 20));
        answerField.setHorizontalAlignment(SwingConstants.CENTER);
        NeoBrutalStyle.styleTextField(answerField);
        answerField.setPreferredSize(new Dimension(380, 48));

        submitButton = new BrutalButton("Submit Answer", Constants.COLOR_PRIMARY);
        submitButton.setPreferredSize(new Dimension(170, 48));

        // Support Enter key to submit
        answerField.addActionListener(e -> {
            if (submitButton.isEnabled()) {
                onSubmit.accept(answerField.getText());
            }
        });
        submitButton.addActionListener(e -> onSubmit.accept(answerField.getText()));

        inputRow.add(answerField, BorderLayout.CENTER);
        inputRow.add(submitButton, BorderLayout.EAST);

        JPanel controlsRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        controlsRow.setOpaque(false);

        hintButton = new BrutalButton("Hint", Constants.COLOR_HIGHLIGHT);
        skipButton = new BrutalButton("Skip", Constants.COLOR_WARNING);
        pauseButton = new BrutalButton("Pause", Constants.COLOR_SECONDARY);
        restartButton = new BrutalButton("Restart", Constants.COLOR_SURFACE);

        submitButton.setToolTipText("Submit your answer (Enter)");
        hintButton.setToolTipText("Reveal a clue (reduces round points)");
        skipButton.setToolTipText("Skip this word (0 points)");
        pauseButton.setToolTipText("Pause countdown (Esc)");
        restartButton.setToolTipText("Restart the game from Round 1");

        hintButton.addActionListener(e -> onHint.run());
        skipButton.addActionListener(e -> onSkip.run());
        pauseButton.addActionListener(e -> onPause.run());
        restartButton.addActionListener(e -> onRestart.run());

        controlsRow.add(hintButton);
        controlsRow.add(skipButton);
        controlsRow.add(pauseButton);
        controlsRow.add(restartButton);

        feedbackCard = new BrutalCard(Constants.COLOR_SUBTLE_SURFACE, new BorderLayout(), 12, 3);
        feedbackLabel = new JLabel("Type your answer and press Enter!", SwingConstants.CENTER);
        feedbackLabel.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        feedbackLabel.setForeground(Constants.COLOR_TEXT_MAIN);
        feedbackCard.add(feedbackLabel, BorderLayout.CENTER);

        bottomSection.add(inputRow);
        bottomSection.add(Box.createVerticalStrut(6));
        bottomSection.add(controlsRow);
        bottomSection.add(Box.createVerticalStrut(4));
        bottomSection.add(feedbackCard);

        shell.add(topSection, BorderLayout.NORTH);
        shell.add(wordCard, BorderLayout.CENTER);
        shell.add(bottomSection, BorderLayout.SOUTH);

        add(shell);
    }

    /**
     * Populates the GamePanel for a newly started round.
     */
    public void displayRound(
            int roundNumber,
            int totalRounds,
            String scrambledWord,
            int wordLength,
            int durationSeconds,
            int currentScore,
            int currentStreak,
            int hintPenalty) {
        roundPill.setText("Round " + roundNumber + " / " + totalRounds);
        scorePill.setText("Score: " + currentScore);
        streakPill.setText("Streak: " + currentStreak);
        progressLabel.setText("Round " + roundNumber + "/" + totalRounds);
        roundProgressBar.setProgress((double) roundNumber / Math.max(1, totalRounds));

        lastRemainingSeconds = durationSeconds;
        timerPill.setText(durationSeconds + "s");
        timerPill.setPillColor(Constants.COLOR_ACCENT);
        timerBar.setProgress(1.0);
        timerBar.setFillColor(Constants.COLOR_ACCENT);

        wordPromptLabel.setText("Unscramble this " + wordLength + "-letter word:");
        renderScrambledTiles(scrambledWord);

        hintBanner.setText("Need a clue? Press Hint (-" + hintPenalty + " pts)");
        hintBanner.setPillColor(Constants.COLOR_SURFACE);

        answerField.setText("");
        setRoundControlsEnabled(true);
        setFeedback("Type your answer and press Enter!", Constants.COLOR_SURFACE);
        answerField.requestFocusInWindow();
    }

    public void updateTimer(int remainingSeconds, long remainingMillis, long totalDurationMillis) {
        this.lastRemainingSeconds = remainingSeconds;
        timerPill.setText(remainingSeconds + "s");

        double ratio = totalDurationMillis <= 0 ? 0.0 : (double) remainingMillis / totalDurationMillis;
        timerBar.setProgress(ratio);

        if (ratio <= 0.25) {
            timerPill.setPillColor(Constants.COLOR_PRIMARY);
            timerBar.setFillColor(Constants.COLOR_PRIMARY);
        } else if (ratio <= 0.55) {
            timerPill.setPillColor(Constants.COLOR_HIGHLIGHT);
            timerBar.setFillColor(Constants.COLOR_HIGHLIGHT);
        } else {
            timerPill.setPillColor(Constants.COLOR_ACCENT);
            timerBar.setFillColor(Constants.COLOR_ACCENT);
        }
    }

    public void updateScoreDisplay(int currentScore, int currentStreak) {
        scorePill.setText("Score: " + currentScore);
        streakPill.setText("Streak: " + currentStreak);
    }

    public void updateHintText(String hintText) {
        hintBanner.setText(hintText);
        hintBanner.setPillColor(Constants.COLOR_HIGHLIGHT);
    }

    public void setFeedback(String message, Color cardColor) {
        feedbackLabel.setText(message);
        feedbackCard.setCardColor(cardColor);

        // Subtle EDT-safe pulse flash when showing colored feedback (non-neutral)
        if (!Constants.COLOR_SURFACE.equals(cardColor)) {
            javax.swing.Timer pulseTimer = new javax.swing.Timer(120, null);
            final int[] step = {0};
            pulseTimer.addActionListener(e -> {
                step[0]++;
                if (step[0] == 1) {
                    feedbackCard.setCardColor(Constants.COLOR_SURFACE);
                } else {
                    feedbackCard.setCardColor(cardColor);
                    pulseTimer.stop();
                }
            });
            pulseTimer.setRepeats(true);
            pulseTimer.start();
        }
    }

    public void setRoundControlsEnabled(boolean enabled) {
        answerField.setEnabled(enabled);
        submitButton.setEnabled(enabled);
        hintButton.setEnabled(enabled);
        skipButton.setEnabled(enabled);
        pauseButton.setEnabled(enabled);
    }

    public int getLastRemainingSeconds() {
        return lastRemainingSeconds;
    }

    public void focusAnswerInput() {
        answerField.requestFocusInWindow();
    }

    private void renderScrambledTiles(String scrambledWord) {
        letterTilesPanel.removeAll();
        Color[] palette = {
                Constants.COLOR_HIGHLIGHT,
                Constants.COLOR_ACCENT,
                Constants.COLOR_SUBTLE_SURFACE,
                Constants.COLOR_SECONDARY,
                Constants.COLOR_WARNING
        };
        for (int i = 0; i < scrambledWord.length(); i++) {
            Color tileColor = palette[i % palette.length];
            letterTilesPanel.add(NeoBrutalStyle.createLetterTile(scrambledWord.charAt(i), tileColor));
        }
        letterTilesPanel.revalidate();
        letterTilesPanel.repaint();
    }
}
