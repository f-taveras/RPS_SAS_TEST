package com.rps.model;

/**
 * Represents the lifecycle state of a game session.
 *
 * WAITING  - Session created, waiting for a second player to join (multiplayer)
 *            or ready to play (single-player after creation).
 * ACTIVE   - Both players are present and the game is in progress.
 * DONE     - The game has ended (future use for a defined end condition).
 *
 * This enum is persisted as a STRING in the database for readability.
 */
public enum GameSessionStatus {
    WAITING,
    ACTIVE,
    DONE
}
