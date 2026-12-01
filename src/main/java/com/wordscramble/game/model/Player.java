package com.wordscramble.game.model;

/**
 * Represents the active player profile for score tracking and persistence.
 */
public class Player {

    public static final String DEFAULT_PLAYER_NAME = "Player";

    private String name;
    private int bestScore;

    public Player() {
        this(DEFAULT_PLAYER_NAME, 0);
    }

    public Player(String name) {
        this(name, 0);
    }

    public Player(String name, int bestScore) {
        setName(name);
        setBestScore(bestScore);
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            this.name = DEFAULT_PLAYER_NAME;
        } else {
            // Strip commas so CSV export remains clean without escaping issues
            this.name = name.trim().replace(",", " ");
        }
    }

    public int getBestScore() {
        return bestScore;
    }

    public final void setBestScore(int bestScore) {
        this.bestScore = Math.max(0, bestScore);
    }

    /**
     * Updates {@code bestScore} if the candidate score is higher.
     *
     * @param candidateScore score achieved in a completed game
     */
    public void updateBestScore(int candidateScore) {
        if (candidateScore > this.bestScore) {
            this.bestScore = candidateScore;
        }
    }
}
