package com.wordscramble.game.ui;

import com.wordscramble.game.model.GameStats;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * Displays final game statistics and post-game actions.
 */
public class ResultPanel extends CanvasPanel {

    private final BrutalPill statusBadge;
    private final JLabel finalScoreValue;
    private final JLabel correctValue;
    private final JLabel incorrectValue;
    private final JLabel skippedValue;
    private final JLabel solvedValue;
    private final JLabel accuracyValue;
    private final JLabel avgTimeValue;
    private final JLabel bestScoreValue;

    public ResultPanel(Runnable onRestart, Runnable onMainMenu) {
        super(new GridBagLayout());

        BrutalCard card = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 16), 18, 6);
        card.setPreferredSize(new Dimension(680, 520));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Game Results", SwingConstants.LEFT);
        title.setFont(NeoBrutalStyle.FONT_HEADING);
        title.setForeground(Constants.COLOR_TEXT_MAIN);

        statusBadge = new BrutalPill("Session Complete", Constants.COLOR_ACCENT);
        header.add(title, BorderLayout.WEST);
        header.add(statusBadge, BorderLayout.EAST);

        // Metrics Grid (8 stat cards matching all required fields)
        JPanel grid = new JPanel(new GridLayout(4, 2, 12, 12));
        grid.setOpaque(false);

        finalScoreValue = createValueLabel();
        bestScoreValue = createValueLabel();
        correctValue = createValueLabel();
        incorrectValue = createValueLabel();
        skippedValue = createValueLabel();
        solvedValue = createValueLabel();
        accuracyValue = createValueLabel();
        avgTimeValue = createValueLabel();

        grid.add(createMetricBox("Final Score", finalScoreValue, Constants.COLOR_HIGHLIGHT));
        grid.add(createMetricBox("Best Score", bestScoreValue, Constants.COLOR_SECONDARY));
        grid.add(createMetricBox("Correct Answers", correctValue, Constants.COLOR_ACCENT));
        grid.add(createMetricBox("Incorrect / Timeout", incorrectValue, Constants.COLOR_SUBTLE_SURFACE));
        grid.add(createMetricBox("Skipped Words", skippedValue, Constants.COLOR_WARNING));
        grid.add(createMetricBox("Total Words Solved", solvedValue, Constants.COLOR_SURFACE));
        grid.add(createMetricBox("Accuracy", accuracyValue, Constants.COLOR_SURFACE));
        grid.add(createMetricBox("Avg Response Time", avgTimeValue, Constants.COLOR_SURFACE));

        // Footer actions
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);
        BrutalButton menuBtn = new BrutalButton("Main Menu", Constants.COLOR_SURFACE);
        BrutalButton restartBtn = new BrutalButton("Play Again", Constants.COLOR_PRIMARY);
        menuBtn.addActionListener(e -> onMainMenu.run());
        restartBtn.addActionListener(e -> onRestart.run());
        footer.add(menuBtn);
        footer.add(restartBtn);

        card.add(header, BorderLayout.NORTH);
        card.add(grid, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
    }

    public void displayResults(GameStats stats, int bestScore, boolean isNewBest) {
        finalScoreValue.setText(String.valueOf(stats.getCurrentScore()));
        bestScoreValue.setText(String.valueOf(bestScore));
        correctValue.setText(String.valueOf(stats.getCorrectAnswers()));
        incorrectValue.setText(String.valueOf(stats.getIncorrectAnswers()));
        skippedValue.setText(String.valueOf(stats.getSkippedWords()));
        solvedValue.setText(String.valueOf(stats.getCorrectAnswers()));
        accuracyValue.setText(String.format("%.1f%%", stats.getAccuracyPercentage()));
        avgTimeValue.setText(String.format("%.2f s", stats.getAverageResponseTimeSeconds()));

        if (isNewBest) {
            statusBadge.setText("New Best Score!");
            statusBadge.setPillColor(Constants.COLOR_HIGHLIGHT);
        } else {
            statusBadge.setText("Session Complete");
            statusBadge.setPillColor(Constants.COLOR_ACCENT);
        }
    }

    private JLabel createValueLabel() {
        JLabel label = new JLabel("0");
        label.setFont(new Font("SansSerif", Font.BOLD, 22));
        label.setForeground(Constants.COLOR_TEXT_MAIN);
        return label;
    }

    private BrutalCard createMetricBox(String caption, JLabel valueLabel, Color bg) {
        BrutalCard box = new BrutalCard(bg, new BorderLayout(), 12, 3);
        JPanel stack = new JPanel();
        stack.setOpaque(false);
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));

        JLabel capLabel = new JLabel(caption);
        capLabel.setFont(NeoBrutalStyle.FONT_PILL);
        capLabel.setForeground(Constants.COLOR_TEXT_SECONDARY);

        stack.add(capLabel);
        stack.add(valueLabel);
        box.add(stack, BorderLayout.CENTER);
        return box;
    }
}
