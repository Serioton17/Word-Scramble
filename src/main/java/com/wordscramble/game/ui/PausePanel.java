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
 * Pause overlay screen that freezes countdown progression and conceals the active
 * scrambled word until the player resumes.
 */
public class PausePanel extends CanvasPanel {

    private final BrutalPill roundPill;
    private final BrutalPill scorePill;
    private final BrutalPill timePill;

    public PausePanel(Runnable onResume, Runnable onRestart, Runnable onMainMenu) {
        super(new GridBagLayout());

        BrutalCard card = new BrutalCard(Constants.COLOR_HIGHLIGHT, new BorderLayout(0, 20), 18, 6);
        card.setPreferredSize(new Dimension(480, 400));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Game Paused", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 32));
        title.setForeground(Constants.COLOR_TEXT_MAIN);
        title.setAlignmentX(CENTER_ALIGNMENT);

        JLabel info = new JLabel("Countdown is frozen. Current round progress is saved.", SwingConstants.CENTER);
        info.setFont(NeoBrutalStyle.FONT_BODY);
        info.setForeground(Constants.COLOR_TEXT_MAIN);
        info.setAlignmentX(CENTER_ALIGNMENT);

        roundPill = new BrutalPill("Round: 1 / 10", Constants.COLOR_SURFACE);
        scorePill = new BrutalPill("Score: 0", Constants.COLOR_ACCENT);
        timePill = new BrutalPill("Time Left: 15s", Constants.COLOR_SUBTLE_SURFACE);

        JPanel pills = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 6));
        pills.setOpaque(false);
        pills.add(roundPill);
        pills.add(scorePill);
        pills.add(timePill);

        top.add(Box.createVerticalStrut(6));
        top.add(title);
        top.add(Box.createVerticalStrut(6));
        top.add(info);
        top.add(Box.createVerticalStrut(12));
        top.add(pills);

        JPanel buttons = new JPanel(new GridLayout(3, 1, 0, 12));
        buttons.setOpaque(false);

        BrutalButton resumeBtn = new BrutalButton("Resume Game", Constants.COLOR_ACCENT);
        BrutalButton restartBtn = new BrutalButton("Restart Game", Constants.COLOR_WARNING);
        BrutalButton menuBtn = new BrutalButton("Main Menu", Constants.COLOR_SURFACE);

        resumeBtn.addActionListener(e -> onResume.run());
        restartBtn.addActionListener(e -> onRestart.run());
        menuBtn.addActionListener(e -> onMainMenu.run());

        buttons.add(resumeBtn);
        buttons.add(restartBtn);
        buttons.add(menuBtn);

        card.add(top, BorderLayout.NORTH);
        card.add(buttons, BorderLayout.CENTER);

        add(card);
    }

    public void updatePausedContext(int round, int totalRounds, int score, int remainingSeconds) {
        roundPill.setText("Round: " + round + " / " + totalRounds);
        scorePill.setText("Score: " + score);
        timePill.setText("Time Left: " + remainingSeconds + "s");
    }
}
