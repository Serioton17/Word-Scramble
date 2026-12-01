package com.wordscramble.game;

import com.wordscramble.game.controller.GameController;
import com.wordscramble.game.model.GameConfig;
import com.wordscramble.game.model.Player;
import com.wordscramble.game.persistence.FileManager;
import com.wordscramble.game.ui.MainFrame;

import javax.swing.SwingUtilities;

/**
 * Application entry point for Tangle - Timed Multithreaded Word Scramble Game.
 *
 * <p>Per Swing threading rules, all GUI creation and updates must occur on the
 * Event Dispatch Thread (EDT). Therefore, {@code main} delegates window startup
 * to {@link SwingUtilities#invokeLater(Runnable)}.</p>
 */
public class Main {

    public static void main(String[] args) {
        // Always launch Swing UI on the Event Dispatch Thread (EDT)
        SwingUtilities.invokeLater(Main::createAndShowApplication);
    }

    private static void createAndShowApplication() {
        GameConfig config = new GameConfig();
        Player player = new Player();
        FileManager fileManager = new FileManager();

        // Restore persisted user preferences and best local score safely
        fileManager.loadConfig(config, player);
        player.setBestScore(fileManager.getBestSavedScore());

        GameController controller = new GameController(config, player, SwingUtilities::invokeLater);
        MainFrame mainFrame = new MainFrame(config, player, controller, fileManager);
        mainFrame.setVisible(true);
    }
}
