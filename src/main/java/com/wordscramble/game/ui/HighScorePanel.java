package com.wordscramble.game.ui;

import com.wordscramble.game.ui.NeoBrutalStyle.BrutalButton;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalCard;
import com.wordscramble.game.ui.NeoBrutalStyle.BrutalPill;
import com.wordscramble.game.ui.NeoBrutalStyle.CanvasPanel;
import com.wordscramble.game.util.Constants;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.List;

/**
 * Displays the top 10 locally persisted high scores in a Neo-Brutalist table.
 */
public class HighScorePanel extends CanvasPanel {

    private final DefaultTableModel tableModel;
    private final JLabel emptyNotice;
    private Runnable onClearRequested;

    public HighScorePanel(Runnable onBackHome) {
        super(new GridBagLayout());

        BrutalCard card = new BrutalCard(Constants.COLOR_SURFACE, new BorderLayout(0, 14), 18, 6);
        card.setPreferredSize(new Dimension(740, 520));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Top 10 High Scores", SwingConstants.LEFT);
        title.setFont(NeoBrutalStyle.FONT_HEADING);
        title.setForeground(Constants.COLOR_TEXT_MAIN);
        header.add(title, BorderLayout.WEST);
        header.add(new BrutalPill("Local Leaderboard", Constants.COLOR_ACCENT), BorderLayout.EAST);

        // Table
        String[] columns = {"Rank", "Player", "Score", "Difficulty", "Correct", "Accuracy", "Date"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setRowHeight(32);
        table.setFont(NeoBrutalStyle.FONT_BODY);
        table.setForeground(Constants.COLOR_TEXT_MAIN);
        table.setBackground(Constants.COLOR_SURFACE);
        table.setGridColor(Constants.COLOR_TEXT_MAIN);
        table.setSelectionBackground(Constants.COLOR_HIGHLIGHT);
        table.setSelectionForeground(Constants.COLOR_TEXT_MAIN);
        table.getTableHeader().setBackground(Constants.COLOR_HIGHLIGHT);
        table.getTableHeader().setForeground(Constants.COLOR_TEXT_MAIN);
        table.getTableHeader().setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        table.getTableHeader().setReorderingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setBorder(BorderFactory.createLineBorder(Constants.COLOR_TEXT_MAIN, Constants.BORDER_THICKNESS));
        scrollPane.getViewport().setBackground(Constants.COLOR_SURFACE);

        emptyNotice = new JLabel("No saved high scores yet. Finish a game to claim #1!", SwingConstants.CENTER);
        emptyNotice.setFont(NeoBrutalStyle.FONT_BODY_BOLD);
        emptyNotice.setForeground(Constants.COLOR_TEXT_SECONDARY);

        JPanel centerWrap = new JPanel(new BorderLayout(0, 8));
        centerWrap.setOpaque(false);
        centerWrap.add(scrollPane, BorderLayout.CENTER);
        centerWrap.add(emptyNotice, BorderLayout.SOUTH);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        BrutalButton clearBtn = new BrutalButton("Clear Scores", Constants.COLOR_SUBTLE_SURFACE);
        BrutalButton backBtn = new BrutalButton("Main Menu", Constants.COLOR_PRIMARY);
        clearBtn.addActionListener(e -> {
            if (onClearRequested != null) {
                onClearRequested.run();
            }
        });
        backBtn.addActionListener(e -> onBackHome.run());
        footer.add(clearBtn);
        footer.add(backBtn);

        card.add(header, BorderLayout.NORTH);
        card.add(centerWrap, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        add(card);
    }

    public void setOnClearRequested(Runnable onClearRequested) {
        this.onClearRequested = onClearRequested;
    }

    /**
     * Replaces table rows with formatted leaderboard rows.
     */
    public void setRows(List<String[]> rows) {
        tableModel.setRowCount(0);
        for (String[] row : rows) {
            tableModel.addRow(row);
        }
        emptyNotice.setVisible(rows.isEmpty());
    }
}
