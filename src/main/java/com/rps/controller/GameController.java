package com.rps.controller;

import com.rps.model.GameResult;
import com.rps.model.GameSession;
import com.rps.model.Move;
import com.rps.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST Controller layer for handling all game session interactions.
 */
@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService gameService;

    @Autowired
    public GameController(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * Endpoint to create a new, unique game session.
     * POST /api/game/create
     */
    @PostMapping("/create")
    public ResponseEntity<GameSession> createSession() {
        // Creates and returns the initial state of the game session
        return ResponseEntity.ok(gameService.createSession());
    }

    /**
     * Endpoint to retrieve the current state of a specific game session.
     * GET /api/game/{sessionId}/state
     */
    @GetMapping("/{sessionId}/state")
    public ResponseEntity<GameSession> getSessionState(@PathVariable String sessionId) {
        return gameService.getSessionById(sessionId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    /**
     * Endpoint to submit moves for a round and calculate the result.
     * POST /api/game/{sessionId}/move
     * Body: {"playerMove": "ROCK", "computerMove": "PAPER"}
     */
    @PostMapping("/{sessionId}/move")
    public ResponseEntity<GameSession> submitMoves(
            @PathVariable String sessionId,
            @RequestBody Map<String, Move> moves) {

        if (moves == null || !moves.containsKey("playerMove") || !moves.containsKey("computerMove")) {
            return ResponseEntity.badRequest().build();
        }

        Move playerMove = moves.get("playerMove");
        Move computerMove = moves.get("computerMove");

        try {
            // The service handles validation (session existence, move submission timing)
            GameSession updatedSession = gameService.submitMoves(sessionId, playerMove, computerMove);
            return ResponseEntity.ok(updatedSession);
        } catch (IllegalArgumentException e) {
            // Handles invalid session ID or general errors
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        } catch (IllegalStateException e) {
            // Handles attempts to submit moves twice in one round
            return ResponseEntity.status(HttpStatus.CONFLICT).body(null);
        }
    }
}
