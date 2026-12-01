package com.wordscramble.game.model;

/**
 * Represents all valid lifecycle states of a Tangle game session.
 *
 * <p>Using an explicit state enum ensures that {@code GameController}
 * can validate transitions (for example, disallowing answer submission
 * while paused or after game over).</p>
 */
public enum GameState {
    /** Player is viewing menus (Home, How to Play, High Scores, Settings). */
    MENU,

    /** A new game session is initialized and ready to begin the first round. */
    READY,

    /** A round is active and the countdown timer is running. */
    PLAYING,

    /** The active round is temporarily suspended and the countdown is frozen. */
    PAUSED,

    /** The current round has finished (correct answer, skip, or timeout). */
    ROUND_COMPLETED,

    /** All rounds have finished (or the player ended the session) and final results are shown. */
    GAME_OVER
}
