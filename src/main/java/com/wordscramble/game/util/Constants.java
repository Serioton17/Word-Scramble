package com.wordscramble.game.util;

import java.awt.Color;

/**
 * Central repository of application-wide constants, UI design tokens,
 * and default configuration values for Tangle.
 *
 * <p>Keeping constants in one final utility class avoids magic numbers
 * scattered across game logic and Swing components.</p>
 */
public final class Constants {

    // Application metadata
    public static final String APP_NAME = "Tangle";
    public static final String APP_SUBTITLE = "Timed Multithreaded Word Scramble Game";
    public static final String APP_VERSION = "1.0.0";

    // Window dimensions
    public static final int WINDOW_WIDTH = 980;
    public static final int WINDOW_HEIGHT = 700;
    public static final int MIN_WINDOW_WIDTH = 860;
    public static final int MIN_WINDOW_HEIGHT = 620;

    // Neo-Brutalism Color Palette (matching UI design direction)
    public static final Color COLOR_BACKGROUND = new Color(0xFA, 0xF5, 0xEE);      // #FAF5EE Warm cream canvas
    public static final Color COLOR_SURFACE = new Color(0xFF, 0xFF, 0xFF);         // #FFFFFF Cards & inputs
    public static final Color COLOR_PRIMARY = new Color(0xFF, 0x6B, 0x6B);         // #FF6B6B Coral red
    public static final Color COLOR_SECONDARY = new Color(0x9B, 0x7E, 0xDE);       // #9B7EDE Soft violet
    public static final Color COLOR_ACCENT = new Color(0x3E, 0xC6, 0xC6);          // #3EC6C6 Teal cyan
    public static final Color COLOR_HIGHLIGHT = new Color(0xFF, 0xE4, 0x5E);       // #FFE45E Bright yellow
    public static final Color COLOR_SUBTLE_SURFACE = new Color(0xF8, 0xC4, 0xC4);  // #F8C4C4 Soft blush pink
    public static final Color COLOR_SUCCESS = new Color(0x3E, 0xC6, 0xC6);         // #3EC6C6 Teal cyan
    public static final Color COLOR_WARNING = new Color(0xFF, 0xA0, 0x6A);         // #FFA06A Warm peach/orange
    public static final Color COLOR_TEXT_MAIN = new Color(0x1A, 0x1A, 0x1A);       // #1A1A1A Near-black
    public static final Color COLOR_TEXT_SECONDARY = new Color(0x59, 0x55, 0x50);  // #595550 Muted charcoal

    // Neo-Brutalism Geometry
    public static final int BORDER_THICKNESS = 2;
    public static final int SHADOW_OFFSET = 4;

    // Default Game Configuration Values
    public static final int DEFAULT_TOTAL_ROUNDS = 10;
    public static final int DEFAULT_EASY_TIME_SECONDS = 15;
    public static final int DEFAULT_BASE_POINTS = 100;
    public static final int DEFAULT_TIME_BONUS_PER_SECOND = 5;
    public static final int DEFAULT_EASY_MULTIPLIER = 1;
    public static final int DEFAULT_HINT_PENALTY = 25;
    public static final int DEFAULT_COMBO_BONUS = 20;

    // Persistence
    public static final int MAX_HIGH_SCORES = 10;
    public static final String DATA_DIRECTORY = "data";
    public static final String SCORES_FILE_PATH = "data/scores.csv";
    public static final String SETTINGS_FILE_PATH = "data/settings.properties";

    private Constants() {
        // Prevent instantiation of utility class
    }
}
