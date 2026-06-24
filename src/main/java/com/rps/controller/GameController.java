package com.rps.controller;

import com.rps.model.GameSession;
import com.rps.model.Move;
import com.rps.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller — entry point for all HTTP requests.
 *
 * Endpoint summary:
 *   POST /api/game/create                  → create a new session
 *   POST /api/game/{id}/join               → join an existing session (multiplayer)
 *   GET  /api/game/{id}/state              → poll session state
 *   POST /api/game/{id}/move               → submit a multiplayer move
 *   POST /api/game/{id}/single-player-move → submit move; backend picks computer move
 *   POST /api/game/{id}/next-round         → reset moves for a fresh round
 *
 * Design principle: controllers are thin. Validation of business rules lives
 * in the service layer. The controller only handles HTTP concerns (status codes,
 * request/response mapping).
 */
@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService gameService;

    @Autowired
    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    // ── Session management ─────────────────────────────────────────────────

    /**
     * Creates a new game session.
     * Body: { "playerName": "Alice" }
     */
    @PostMapping("/create")
    public ResponseEntity<GameSession> createSession(@RequestBody Map<String, String> body) {
        String playerName = body.get("playerName");
        if (playerName == null || playerName.isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                             .body(gameService.createSession(playerName.trim()));
    }

    /**
     * Joins an existing WAITING session as player two.
     * Body: { "playerName": "Bob" }
     */
    @PostMapping("/{sessionId}/join")
    public ResponseEntity<GameSession> joinSession(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {

        String playerName = body.get("playerName");
        if (playerName == null || playerName.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            return ResponseEntity.ok(gameService.joinSession(sessionId, playerName.trim()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    /**
     * Retrieves the current snapshot of a session.
     * The frontend polls this endpoint after submitting a move in multiplayer.
     */
    @GetMapping("/{sessionId}/state")
    public ResponseEntity<GameSession> getSessionState(@PathVariable String sessionId) {
        return gameService.getSessionById(sessionId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    // ── Move submission ────────────────────────────────────────────────────

    /**
     * Single-player move: player submits their move; the server picks a random
     * computer move, resolves the round, and returns the updated session.
     *
     * The computer move is generated server-side intentionally — this prevents
     * the client from predicting or manipulating the computer's choice.
     *
     * Body: { "move": "ROCK" }
     */
    @PostMapping("/{sessionId}/single-player-move")
    public ResponseEntity<GameSession> singlePlayerMove(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {

        Move move = parseMove(body.get("move"));
        if (move == null) {
            return ResponseEntity.badRequest().build();
        }

        try {
            return ResponseEntity.ok(gameService.submitSinglePlayerMove(sessionId, move));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Multiplayer move: each player submits independently.
     * When both players have submitted, the round resolves automatically.
     *
     * Body: { "playerName": "Alice", "move": "SCISSORS" }
     */
    @PostMapping("/{sessionId}/move")
    public ResponseEntity<GameSession> submitMove(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {

        String playerName = body.get("playerName");
        Move move = parseMove(body.get("move"));

        if (playerName == null || playerName.isBlank() || move == null) {
            return ResponseEntity.badRequest().build();
        }

        try {
            return ResponseEntity.ok(gameService.submitMove(sessionId, playerName.trim(), move));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                                 .build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    /**
     * Marks a player as ready to begin the next round.
     *
     * The server resets the round automatically once BOTH players have called
     * this endpoint — preventing either player from unilaterally advancing state.
     *
     * Body: { "playerName": "Alice" }
     * Returns 200 with updated session (reset if both ready, unchanged if only one ready).
     * Returns 409 if called before a round is complete (lastResult is null).
     */
    @PostMapping("/{sessionId}/ready")
    public ResponseEntity<GameSession> markReady(
            @PathVariable String sessionId,
            @RequestBody Map<String, String> body) {

        String playerName = body.get("playerName");
        if (playerName == null || playerName.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        try {
            return ResponseEntity.ok(gameService.markReady(sessionId, playerName.trim()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    /**
     * Safely parses a move string to the Move enum.
     * Returns null (rather than throwing) so the controller can return 400.
     */
    private Move parseMove(String moveStr) {
        if (moveStr == null || moveStr.isBlank()) return null;
        try {
            return Move.valueOf(moveStr.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null; // Unknown move value
        }
    }
}
