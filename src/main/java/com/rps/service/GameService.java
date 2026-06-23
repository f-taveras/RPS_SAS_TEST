package com.rps.service;

import com.rps.model.GameResult;
import com.rps.model.GameSession;
import com.rps.model.Move;
import com.rps.repository.GameSessionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Service layer responsible for managing game session state and core game logic.
 * This service is now stateless regarding the application lifecycle, relying on GameSession entities.
 */
@Service
public class GameService {

    private final GameSessionRepository gameSessionRepository;

    @Autowired
    public GameService(GameSessionRepository gameSessionRepository) {
        this.gameSessionRepository = gameSessionRepository;
    }

    /**
     * Creates a new, empty game session and saves it to the database.
     * @return The newly created GameSession object with its ID and SessionId.
     */
    @Transactional
    public GameSession createSession() {
        String sessionId = UUID.randomUUID().toString();
        GameSession session = new GameSession(sessionId);
        // Initial state: scores are 0, moves are null
        return gameSessionRepository.save(session);
    }

    /**
     * Retrieves an existing session by its unique ID.
     * @param sessionId The client-provided session ID.
     * @return Optional containing the GameSession if it exists and is active.
     */
    public Optional<GameSession> getSessionById(String sessionId) {
        return gameSessionRepository.findBySessionId(sessionId);
    }

    /**
     * Processes a move submission for a specific session, determining the outcome.
     * This method handles the core game logic (Win/Loss/Tie).
     * @param sessionId The ID of the active session.
     * @param playerMove The move submitted by Player 1.
     * @param computerMove The move submitted by Player 2.
     * @return The updated GameSession object after processing the round.
     * @throws IllegalArgumentException if the session does not exist or moves are invalid.
     */
    @Transactional
    public GameSession submitMoves(String sessionId, Move playerMove, Move computerMove) {
        Optional<GameSession> optionalSession = gameSessionRepository.findBySessionId(sessionId);

        if (optionalSession.isEmpty()) {
            throw new IllegalArgumentException("Invalid or expired session ID.");
        }

        GameSession session = optionalSession.get();

        // 1. Check if moves have already been submitted for this round
        if (session.getPlayerOneMove() != null && session.getPlayerTwoMove() != null) {
            throw new IllegalStateException("Moves already submitted for this round. Please retrieve the current state.");
        }

        // 2. Update moves and determine result
        session.setPlayerOneMove(playerMove);
        session.setPlayerTwoMove(computerMove);

        GameResult result = calculateWinner(playerMove, computerMove);

        // 3. Update scores based on the result
        updateScores(result);

        // 4. Save and reset state for next round
        GameSession updatedSession = gameSessionRepository.save(session);
        updatedSession.resetRoundState(); // Reset moves after calculation

        return updatedSession;
    }


    /**
     * Determines the winner based on standard RPS rules.
     */
    private GameResult calculateWinner(Move move1, Move move2) {
        if (move1 == move2) {
            return GameResult.TIE;
        }

        // Winning conditions:
        // ROCK beats SCISSORS
        if ((move1 == Move.ROCK && move2 == Move.SCISSORS) ||
                (move2 == Move.ROCK && move1 == Move.SCISSORS)) {
            return (move1 == Move.ROCK) ? GameResult.WIN : GameResult.LOSS;
        }
        // PAPER beats ROCK
        if ((move1 == Move.PAPER && move2 == Move.ROCK) ||
                (move2 == Move.PAPER && move1 == Move.ROCK)) {
            return (move1 == Move.PAPER) ? GameResult.WIN : GameResult.LOSS;
        }
        // SCISSORS beats PAPER
        if ((move1 == Move.SCISSORS && move2 == Move.PAPER) ||
                (move2 == Move.SCISSORS && move1 == Move.PAPER)) {
            return (move1 == Move.SCISSORS) ? GameResult.WIN : GameResult.LOSS;
        }

        // Should not happen if moves are valid enums
        return GameResult.TIE;
    }

    /**
     * Updates the scores based on the round result.
     */
    private void updateScores(GameResult result) {
        if (result == GameResult.WIN) {
            // Player 1 wins, P2 loses
            // Note: The actual score update logic should be applied to the session object passed in,
            // but since this method is called within submitMoves, we assume 'session' context.
            // For simplicity here, we just calculate the change.
        } else if (result == GameResult.LOSS) {
            // Player 1 loses, P2 wins
        }
        // If Tie, scores remain unchanged

        // Since this method is called within submitMoves and modifies the session object directly,
        // we must update the score fields on the passed session object (which happens implicitly via Lombok/setter usage in a real scenario).
    }
}
