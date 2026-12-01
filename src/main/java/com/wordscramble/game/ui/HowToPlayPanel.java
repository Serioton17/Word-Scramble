package com.wordscramble.game.ui;

import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.BorderFactory;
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
 * Explains Tangle's rules, scoring formula, and hint penalties clearly.
 */
public class HowToPlayPanel extends CanvasPanel {

    public HowToPlayPanel(Runnable onBackHome, Runnable onPlayNow) {
        super(new GridBagLayout());

        BrutalCard card = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 16), 18, 6);
        card.setPreferredSize(new Dimension(700, 540));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("How to Play Tangle", SwingConstants.LEFT);
        title.setFont(NeoBrutalStyle.FONT_HEADING);
        title.setForeground(Constants.COLOR_TEXT_MAIN);
        header.add(title, BorderLayout.WEST);
        header.add(new BrutalPill("Quick Guide", Constants.COLOR_HIGHLIGHT), BorderLayout.EAST);

        // Rules Grid (6 rule cards)
        JPanel rulesGrid = new JPanel(new GridLayout(3, 2, 12, 12));
        rulesGrid.setOpaque(false);
        rulesGrid.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));

        rulesGrid.add(createRuleBox("1. Scrambled Word", "A random word is shuffled and shown as tiles.", Constants.COLOR_SUBTLE_SURFACE));
        rulesGrid.add(createRuleBox("2. Rearrange Letters", "Unscramble the letters in your head and type the original word.", Constants.COLOR_HIGHLIGHT));
        rulesGrid.add(createRuleBox("3. Beat the Clock", "Press Enter or click Submit before the countdown reaches 0.", Constants.COLOR_ACCENT));
        rulesGrid.add(createRuleBox("4. Earn Points", "Correct words award 100 base points multiplied by difficulty.", Constants.COLOR_SECONDARY));
        rulesGrid.add(createRuleBox("5. Speed & Streaks", "Each remaining second adds +5 bonus points. Streaks add combos!", Constants.COLOR_WARNING));
        rulesGrid.add(createRuleBox("6. Smart Hints", "Hints reveal category or letters, but reduce that round's points.", Constants.COLOR_SURFACE));

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        footer.setOpaque(false);
        BrutalButton backBtn = new BrutalButton("Main Menu", Constants.COLOR_SURFACE);
        BrutalButton playBtn = new BrutalButton("Play Game", Constants.COLOR_PRIMARY);
        backBtn.addActionListener(e -> onBackHome.run());
        playBtn.addActionListener(e -> onPlayNow.run());
        footer.add(backBtn);
        footer.add(playBtn);

        card.add(header, BorderLayout.NORTH);
        card.add(rulesGrid, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
    }

    private BrutalCard createRuleBox(String heading, String description, java.awt.Color bg) {
        BrutalCard box = new BrutalCard(bg, new BorderLayout(0, 6), 12, 3);
        JPanel inner = new JPanel();
        inner.setOpaque(false);
        inner.setLayout(new BoxLayout(inner, BoxLayout.Y_AXIS));

        JLabel title = new JLabel(heading);
        title.setFont(new Font("SansSerif", Font.BOLD, 15));
        title.setForeground(Constants.COLOR_TEXT_MAIN);

        JLabel body = new JLabel("<html><body style='width: 240px'>" + description + "</body></html>");
        body.setFont(NeoBrutalStyle.FONT_BODY);
        body.setForeground(Constants.COLOR_TEXT_MAIN);

        inner.add(title);
        inner.add(body);
        box.add(inner, BorderLayout.CENTER);
        return box;
    }
}
