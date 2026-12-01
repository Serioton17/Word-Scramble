package com.wordscramble.game.ui;

import com.wordscramble.game.model.Difficulty;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.model.WordCategory;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.awt.GridLayout;

/**
 * Settings screen allowing players to customize player name, category filter,
 * difficulty mode, rounds per game, and scoring toggles.
 */
public class SettingsPanel extends CanvasPanel {

    private final GameConfig config;
    private final Player player;

    private final JTextField playerNameField;
    private final JComboBox<String> categoryCombo;
    private final JComboBox<Difficulty> difficultyCombo;
    private final JComboBox<Integer> roundsCombo;
    private final JCheckBox comboCheckBox;
    private final JCheckBox autoSaveCheckBox;
    private final BrutalPill statusPill;

    private Runnable onSettingsSaved;

    public SettingsPanel(GameConfig config, Player player, Runnable onBackHome) {
        super(new GridBagLayout());
        this.config = config;
        this.player = player;

        BrutalCard card = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 16), 18, 6);
        card.setPreferredSize(new Dimension(640, 500));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Game Settings", SwingConstants.LEFT);
        title.setFont(NeoBrutalStyle.FONT_HEADING);
        title.setForeground(Constants.COLOR_TEXT_MAIN);
        statusPill = new BrutalPill("Easy Mode Default", Constants.COLOR_HIGHLIGHT);
        header.add(title, BorderLayout.WEST);
        header.add(statusPill, BorderLayout.EAST);

        // Form fields
        JPanel form = new JPanel(new GridLayout(6, 2, 14, 14));
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        playerNameField = new JTextField(player.getName());
        NeoBrutalStyle.styleTextField(playerNameField);

        categoryCombo = new JComboBox<>();
        categoryCombo.addItem("All Categories");
        for (WordCategory cat : WordCategory.values()) {
            categoryCombo.addItem(cat.getDisplayName());
        }
        styleCombo(categoryCombo);

        difficultyCombo = new JComboBox<>(Difficulty.values());
        styleCombo(difficultyCombo);

        roundsCombo = new JComboBox<>(new Integer[]{5, 10, 15, 20});
        styleCombo(roundsCombo);

        comboCheckBox = new JCheckBox("Enable streak combo bonus (+20 pts)");
        comboCheckBox.setOpaque(false);
        comboCheckBox.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        comboCheckBox.setForeground(Constants.COLOR_TEXT_MAIN);

        autoSaveCheckBox = new JCheckBox("Auto-save high scores locally");
        autoSaveCheckBox.setOpaque(false);
        autoSaveCheckBox.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        autoSaveCheckBox.setForeground(Constants.COLOR_TEXT_MAIN);

        form.add(createFieldLabel("Player Name:"));
        form.add(playerNameField);
        form.add(createFieldLabel("Word Category:"));
        form.add(categoryCombo);
        form.add(createFieldLabel("Difficulty Mode:"));
        form.add(difficultyCombo);
        form.add(createFieldLabel("Rounds per Game:"));
        form.add(roundsCombo);
        form.add(createFieldLabel("Combo Bonus:"));
        form.add(comboCheckBox);
        form.add(createFieldLabel("Score Persistence:"));
        form.add(autoSaveCheckBox);

        // Footer buttons
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        BrutalButton resetBtn = new BrutalButton("Reset Defaults", Constants.COLOR_WARNING);
        BrutalButton backBtn = new BrutalButton("Main Menu", Constants.COLOR_SURFACE);
        BrutalButton saveBtn = new BrutalButton("Save Settings", Constants.COLOR_ACCENT);

        resetBtn.addActionListener(e -> {
            config.resetToDefaults();
            loadFromConfig();
            statusPill.setText("Defaults Restored");
            statusPill.setPillColor(Constants.COLOR_HIGHLIGHT);
        });
        saveBtn.addActionListener(e -> {
            applyToConfig();
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
            statusPill.setText("Settings Saved!");
            statusPill.setPillColor(Constants.COLOR_ACCENT);
        });
        backBtn.addActionListener(e -> onBackHome.run());

        footer.add(resetBtn);
        footer.add(backBtn);
        footer.add(saveBtn);

        card.add(header, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
        loadFromConfig();
    }

    public void setOnSettingsSaved(Runnable onSettingsSaved) {
        this.onSettingsSaved = onSettingsSaved;
    }

    public void loadFromConfig() {
        playerNameField.setText(player.getName());
        if (config.getSelectedCategory() == null) {
            categoryCombo.setSelectedIndex(0);
        } else {
            categoryCombo.setSelectedItem(config.getSelectedCategory().getDisplayName());
        }
        difficultyCombo.setSelectedItem(config.getDifficulty());
        roundsCombo.setSelectedItem(config.getTotalRounds());
        comboCheckBox.setSelected(config.isComboEnabled());
        autoSaveCheckBox.setSelected(config.isAutoSaveHighScore());
        statusPill.setText(config.getDifficulty().getDisplayName() + " Mode (" + config.getTimePerRoundSeconds() + "s)");
    }

    private void applyToConfig() {
        player.setName(playerNameField.getText());
        int catIdx = categoryCombo.getSelectedIndex();
        config.setSelectedCategory(catIdx <= 0 ? null : WordCategory.values()[catIdx - 1]);

        Difficulty diff = (Difficulty) difficultyCombo.getSelectedItem();
        if (diff != null) {
            config.setDifficulty(diff);
        }
        Integer rounds = (Integer) roundsCombo.getSelectedItem();
        if (rounds != null) {
            config.setTotalRounds(rounds);
        }
        config.setComboEnabled(comboCheckBox.isSelected());
        config.setAutoSaveHighScore(autoSaveCheckBox.isSelected());
    }

    private JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        label.setForeground(Constants.COLOR_TEXT_MAIN);
        return label;
    }

    private <T> void styleCombo(JComboBox<T> combo) {
        combo.setBackground(Constants.COLOR_SURFACE);
        combo.setForeground(Constants.COLOR_TEXT_MAIN);
        combo.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        combo.setBorder(BorderFactory.createLineBorder(Constants.COLOR_TEXT_MAIN, Constants.BORDER_THICKNESS));
    }
}
