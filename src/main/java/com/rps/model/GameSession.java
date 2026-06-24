package com.rps.model;

import jakarta.persistence.*;

/**
 * JPA Entity representing an active game session.
 *
 * A session holds the identity of the two players, their current-round moves,
 * cumulative scores, the status of the session lifecycle, and the result of
 * the most recently completed round (so the frontend can display it).
 *
 * Design note: moves are NOT reset until the next round begins, so the
 * frontend can always read what both players played last.
 */
@Entity
@Table(name = "game_sessions")
public class GameSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Client-facing unique identifier shared between players to join. */
    @Column(unique = true, nullable = false)
    private String sessionId;

    // ── Player identity ────────────────────────────────────────────────────
    private String playerOne;   // Name / username of player 1
    private String playerTwo;   // Name / username of player 2 (null until joined)

    // ── Current-round moves (null = not yet submitted this round) ──────────
    @Enumerated(EnumType.STRING)
    private Move playerOneMove;

    @Enumerated(EnumType.STRING)
    private Move playerTwoMove;

    // ── Cumulative scores ──────────────────────────────────────────────────
    private int playerOneScore = 0;
    private int playerTwoScore = 0;

    /**
     * Result of the last completed round, from player ONE's perspective.
     * Null before any round has been played.
     */
    @Enumerated(EnumType.STRING)
    private GameResult lastResult;

    /** Lifecycle status of this session. */
    @Enumerated(EnumType.STRING)
    private GameSessionStatus status;

    /**
     * Ready-up flags for the next round.
     * Both must be true before the server resets moves for a fresh round.
     * Cleared automatically by resetMoves().
     */
    private boolean playerOneReady = false;
    private boolean playerTwoReady = false;

    // ── Constructors ───────────────────────────────────────────────────────

    /** Required no-arg constructor for JPA. */
    public GameSession() {}

    /** Convenience constructor used by GameService.createSession(). */
    public GameSession(String sessionId, String playerOne) {
        this.sessionId = sessionId;
        this.playerOne = playerOne;
        this.status = GameSessionStatus.WAITING;
    }

    // ── Getters & Setters ──────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getPlayerOne() { return playerOne; }
    public void setPlayerOne(String playerOne) { this.playerOne = playerOne; }

    public String getPlayerTwo() { return playerTwo; }
    public void setPlayerTwo(String playerTwo) { this.playerTwo = playerTwo; }

    public Move getPlayerOneMove() { return playerOneMove; }
    public void setPlayerOneMove(Move playerOneMove) { this.playerOneMove = playerOneMove; }

    public Move getPlayerTwoMove() { return playerTwoMove; }
    public void setPlayerTwoMove(Move playerTwoMove) { this.playerTwoMove = playerTwoMove; }

    public int getPlayerOneScore() { return playerOneScore; }
    public void setPlayerOneScore(int playerOneScore) { this.playerOneScore = playerOneScore; }

    public int getPlayerTwoScore() { return playerTwoScore; }
    public void setPlayerTwoScore(int playerTwoScore) { this.playerTwoScore = playerTwoScore; }

    public GameResult getLastResult() { return lastResult; }
    public void setLastResult(GameResult lastResult) { this.lastResult = lastResult; }

    public GameSessionStatus getStatus() { return status; }
    public void setStatus(GameSessionStatus status) { this.status = status; }

    public boolean isPlayerOneReady() { return playerOneReady; }
    public void setPlayerOneReady(boolean playerOneReady) { this.playerOneReady = playerOneReady; }

    public boolean isPlayerTwoReady() { return playerTwoReady; }
    public void setPlayerTwoReady(boolean playerTwoReady) { this.playerTwoReady = playerTwoReady; }

    /**
     * Clears both moves and ready-up flags to prepare for the next round.
     * Called automatically by GameService once both players have marked ready.
     */
    public void resetMoves() {
        this.playerOneMove = null;
        this.playerTwoMove = null;
        this.playerOneReady = false;
        this.playerTwoReady = false;
    }
}
