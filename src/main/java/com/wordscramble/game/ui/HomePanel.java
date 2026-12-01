package com.wordscramble.game.ui;

import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * Home / Main Menu screen for Tangle.
 */
public class HomePanel extends CanvasPanel {

    private final BrutalPill playerBadge;
    private final BrutalButton playButton;
    private final BrutalButton howToPlayButton;
    private final BrutalButton highScoresButton;
    private final BrutalButton settingsButton;
    private final BrutalButton exitButton;

    public HomePanel(
            Runnable onPlay,
            Runnable onHowToPlay,
            Runnable onHighScores,
            Runnable onSettings,
            Runnable onExit) {
        super(new GridBagLayout());

        BrutalCard centerWrapper = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 18), 18, 6);
        centerWrapper.setPreferredSize(new Dimension(620, 520));

        // Top hero banner
        JPanel heroPanel = new JPanel();
        heroPanel.setOpaque(false);
        heroPanel.setLayout(new BoxLayout(heroPanel, BoxLayout.Y_AXIS));

        BrutalCard logoIcon = new BrutalCard(Constants.COLOR_PRIMARY, new BorderLayout(), 14, 4);
        logoIcon.setPreferredSize(new Dimension(72, 72));
        logoIcon.setMaximumSize(new Dimension(72, 72));
        JLabel iconGlyph = new JLabel("T", SwingConstants.CENTER);
        iconGlyph.setFont(new Font("SansSerif", Font.BOLD, 34));
        iconGlyph.setForeground(Constants.COLOR_TEXT_MAIN);
        logoIcon.add(iconGlyph, BorderLayout.CENTER);
        logoIcon.setAlignmentX(CENTER_ALIGNMENT);

        JLabel titleLabel = new JLabel(Constants.APP_NAME, SwingConstants.CENTER);
        titleLabel.setFont(NeoBrutalStyle.FONT_TITLE);
        titleLabel.setForeground(Constants.COLOR_TEXT_MAIN);
        titleLabel.setAlignmentX(CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel(
                "Unscramble words before the multithreaded clock runs out!",
                SwingConstants.CENTER
        );
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 16));
        subtitleLabel.setForeground(Constants.COLOR_TEXT_SECONDARY);
        subtitleLabel.setAlignmentX(CENTER_ALIGNMENT);

        JPanel pillRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        pillRow.setOpaque(false);
        pillRow.add(new BrutalPill("10 Rounds", Constants.COLOR_SURFACE));
        pillRow.add(new BrutalPill("6 Categories", Constants.COLOR_SECONDARY));
        pillRow.add(new BrutalPill("Time Bonus", Constants.COLOR_ACCENT));
        pillRow.add(new BrutalPill("Easy Mode", Constants.COLOR_HIGHLIGHT));

        playerBadge = new BrutalPill("Player: Player  |  Best: 0", Constants.COLOR_SUBTLE_SURFACE);
        JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        badgeRow.setOpaque(false);
        badgeRow.add(playerBadge);

        heroPanel.add(Box.createVerticalStrut(6));
        heroPanel.add(logoIcon);
        heroPanel.add(Box.createVerticalStrut(10));
        heroPanel.add(titleLabel);
        heroPanel.add(Box.createVerticalStrut(4));
        heroPanel.add(subtitleLabel);
        heroPanel.add(Box.createVerticalStrut(10));
        heroPanel.add(pillRow);
        heroPanel.add(Box.createVerticalStrut(4));
        heroPanel.add(badgeRow);

        // Navigation buttons stack
        JPanel buttonStack = new JPanel(new GridLayout(5, 1, 0, 10));
        buttonStack.setOpaque(false);

        playButton = new BrutalButton("Play Game", Constants.COLOR_PRIMARY);
        playButton.setFont(new Font("SansSerif", Font.BOLD, 16));
        howToPlayButton = new BrutalButton("How to Play", Constants.COLOR_SECONDARY);
        highScoresButton = new BrutalButton("High Scores", Constants.COLOR_ACCENT);
        settingsButton = new BrutalButton("Settings", Constants.COLOR_HIGHLIGHT);
        exitButton = new BrutalButton("Exit", Constants.COLOR_SUBTLE_SURFACE);

        playButton.addActionListener(e -> onPlay.run());
        howToPlayButton.addActionListener(e -> onHowToPlay.run());
        highScoresButton.addActionListener(e -> onHighScores.run());
        settingsButton.addActionListener(e -> onSettings.run());
        exitButton.addActionListener(e -> onExit.run());

        buttonStack.add(playButton);
        buttonStack.add(howToPlayButton);
        buttonStack.add(highScoresButton);
        buttonStack.add(settingsButton);
        buttonStack.add(exitButton);

        centerWrapper.add(heroPanel, BorderLayout.NORTH);
        centerWrapper.add(buttonStack, BorderLayout.CENTER);

        add(centerWrapper);
    }

    public void updatePlayerSummary(String playerName, int bestScore, String difficultyName) {
        playerBadge.setText("Player: " + playerName + "  |  Mode: " + difficultyName + "  |  Best: " + bestScore);
    }
}
