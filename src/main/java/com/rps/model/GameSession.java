package com.rps.model;

import jakarta.persistence.*;
import lombok.Data;

/**
 * JPA Entity representing an active game session between two players.
 */
@Entity
@Table(name = "game_sessions")
@Data
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Unique identifier for the session (used by client/frontend)
    @Column(unique = true, nullable = false)
    private String sessionId;

    // Player 1 details
    private Move playerOneMove;
    private int playerOneScore = 0;

    // Player 2 details
    private Move playerTwoMove;
    private int playerTwoScore = 0;

    /**
     * Constructor for creating a new session.
     */
    public GameSession(String sessionId) {
        this.sessionId = sessionId;
    }

    /**
     * Method to reset the state of the game after a round is played.
     */
    public void resetRoundState() {
        this.playerOneMove = null;
        this.playerTwoMove = null;
    }
}
