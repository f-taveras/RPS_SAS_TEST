package com.rps.service;

import com.rps.model.*;
import com.rps.repository.GameSessionRepository;
import com.rps.repository.RuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Core service layer containing all game logic.
 *
 * Architecture notes (interview talking points):
 *  - This service is stateless: all game state lives in the DB via GameSession.
 *  - Win conditions are DB-driven (Rule table), not hard-coded if/else chains.
 *    This means adding Lizard/Spock is just a DB insert + new enum value.
 *  - Scores are persisted per-session, supporting concurrent games.
 *  - Computer move generation is server-side only — the client never sees the
 *    logic, preventing cheating.
 */
@Service
public class GameService {

    private final GameSessionRepository gameSessionRepository;
    private final RuleRepository ruleRepository;
    private final Random random = new Random();

    @Autowired
    public GameService(GameSessionRepository gameSessionRepository,
                       RuleRepository ruleRepository) {
        this.gameSessionRepository = gameSessionRepository;
        this.ruleRepository = ruleRepository;
    }

    // ── Session lifecycle ──────────────────────────────────────────────────

    private String generateShortSessionId() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            sb.append(characters.charAt(random.nextInt(characters.length())));
        }
        return sb.toString();
    }

    /**
     * Creates a new game session for playerOne.
     * Status is set to WAITING — a second player must join for multiplayer,
     * or the session can be used immediately for single-player.
     *
     * @param playerOneName Display name of the creating player.
     * @return The persisted GameSession with a unique sessionId.
     */
    @Transactional
    public GameSession createSession(String playerOneName) {
        String sessionId;
        do {
            sessionId = generateShortSessionId();
        } while (gameSessionRepository.findBySessionId(sessionId).isPresent());
        GameSession session = new GameSession(sessionId, playerOneName);
        return gameSessionRepository.save(session);
    }

    /**
     * Allows a second player to join an existing WAITING session.
     * Transitions session status from WAITING → ACTIVE.
     *
     * @param sessionId    The unique session identifier.
     * @param playerTwoName Display name of the joining player.
     * @return The updated GameSession.
     * @throws IllegalArgumentException if session does not exist.
     * @throws IllegalStateException    if session is not in WAITING state.
     */
    @Transactional
    public GameSession joinSession(String sessionId, String playerTwoName) {
        GameSession session = findSessionOrThrow(sessionId);

        if (session.getStatus() != GameSessionStatus.WAITING) {
            throw new IllegalStateException("Session is not open for joining.");
        }

        session.setPlayerTwo(playerTwoName);
        session.setStatus(GameSessionStatus.ACTIVE);
        return gameSessionRepository.save(session);
    }

    /**
     * Retrieves the current state of a session.
     */
    public Optional<GameSession> getSessionById(String sessionId) {
        return gameSessionRepository.findBySessionId(sessionId);
    }

    // ── Single-player flow ─────────────────────────────────────────────────

    /**
     * Handles a full single-player round in one request.
     *
     * The backend generates the computer's move server-side — the client
     * only sends the player's choice. This keeps game logic off the client
     * and prevents any possibility of move manipulation.
     *
     * @param sessionId  The session to play in.
     * @param playerMove The move chosen by the human player.
     * @return The updated GameSession (with moves, scores, lastResult set).
     */
    @Transactional
    public GameSession submitSinglePlayerMove(String sessionId, Move playerMove) {
        GameSession session = findSessionOrThrow(sessionId);

        // Reset any previous round's moves before recording new ones
        session.resetMoves();

        Move computerMove = getComputerMove();
        session.setPlayerOneMove(playerMove);
        session.setPlayerTwoMove(computerMove);   // Player 2 = computer

        GameResult result = calculateWinner(playerMove, computerMove);
        session.setLastResult(result);
        updateScores(session, result);

        return gameSessionRepository.save(session);
    }

    // ── Multiplayer flow ───────────────────────────────────────────────────

    /**
     * Records a single player's move for the current round.
     *
     * When both players have submitted, the round is automatically resolved:
     * scores updated, lastResult set. The client can poll /state to detect
     * when the round is complete (both moves non-null).
     *
     * @param sessionId  The session to submit to.
     * @param playerName Must match session.playerOne or session.playerTwo.
     * @param move       The chosen move.
     * @return The updated GameSession.
     */
    @Transactional
    public GameSession submitMove(String sessionId, String playerName, Move move) {
        GameSession session = findSessionOrThrow(sessionId);

        if (session.getStatus() != GameSessionStatus.ACTIVE) {
            throw new IllegalStateException(
                    "Session is not active. Both players must be present before submitting moves.");
        }

        // Determine which player is submitting and record their move
        if (playerName.equals(session.getPlayerOne())) {
            if (session.getPlayerOneMove() != null) {
                throw new IllegalStateException("Player one has already submitted a move this round.");
            }
            session.setPlayerOneMove(move);

        } else if (playerName.equals(session.getPlayerTwo())) {
            if (session.getPlayerTwoMove() != null) {
                throw new IllegalStateException("Player two has already submitted a move this round.");
            }
            session.setPlayerTwoMove(move);

        } else {
            throw new IllegalArgumentException("Player '" + playerName + "' is not part of this session.");
        }

        // If both moves are now present, resolve the round
        if (session.getPlayerOneMove() != null && session.getPlayerTwoMove() != null) {
            GameResult result = calculateWinner(session.getPlayerOneMove(), session.getPlayerTwoMove());
            session.setLastResult(result);
            updateScores(session, result);
        }

        return gameSessionRepository.save(session);
    }

    /**
     * Records that a player is ready to begin the next round.
     *
     * The round only resets once BOTH players have called this — eliminating
     * the race condition where either player could fire-and-forget reset.
     *
     * Guard conditions:
     *  - Session must be ACTIVE.
     *  - A round must have just completed (lastResult != null).
     *  - playerName must belong to this session.
     *
     * Calling markReady twice for the same player before the opponent responds
     * is idempotent (no error, no side effect).
     *
     * @param sessionId  The session to mark ready in.
     * @param playerName The player acknowledging they are ready.
     * @return The updated GameSession.
     */
    @Transactional
    public GameSession markReady(String sessionId, String playerName) {
        GameSession session = findSessionOrThrow(sessionId);

        if (session.getStatus() != GameSessionStatus.ACTIVE) {
            throw new IllegalStateException("Session is not active.");
        }

        if (session.getLastResult() == null) {
            throw new IllegalStateException(
                "Cannot ready up before a round is complete.");
        }

        // Record this player's acknowledgement
        if (playerName.equals(session.getPlayerOne())) {
            session.setPlayerOneReady(true);
        } else if (playerName.equals(session.getPlayerTwo())) {
            session.setPlayerTwoReady(true);
        } else {
            throw new IllegalArgumentException(
                "Player '" + playerName + "' is not part of this session.");
        }

        // Auto-reset the round the moment both players are ready
        if (session.isPlayerOneReady() && session.isPlayerTwoReady()) {
            session.setLastResult(null);
            session.resetMoves(); // also clears both ready flags
        }

        return gameSessionRepository.save(session);
    }

    /**
     * Resets the moves on a session to start a fresh round.
     * Private — external callers should use markReady() to ensure both players
     * have acknowledged before the round advances.
     */
    @Transactional
    private GameSession resetRound(String sessionId) {
        GameSession session = findSessionOrThrow(sessionId);
        session.resetMoves();
        session.setLastResult(null);
        return gameSessionRepository.save(session);
    }

    // ── Game logic ─────────────────────────────────────────────────────────

    /**
     * Selects a random computer move server-side.
     * Using Move.values() ensures any new moves added to the enum are
     * automatically included without changing this method.
     */
    public Move getComputerMove() {
        Move[] moves = Move.values();
        return moves[random.nextInt(moves.length)];
    }

    /**
     * Determines the winner using the Rule table (database-driven logic).
     *
     * Lookup: "Does any rule say move1 beats move2?"
     * If yes → WIN for player one.
     * If no tie and no win rule → LOSS for player one.
     *
     * @param playerOneMove Move submitted by player one.
     * @param playerTwoMove Move submitted by player two.
     * @return GameResult from player ONE's perspective.
     */
    private GameResult calculateWinner(Move playerOneMove, Move playerTwoMove) {
        if (playerOneMove == playerTwoMove) {
            return GameResult.TIE;
        }

        // Query the Rule table: does player one's move beat player two's?
        List<Rule> winningRules = ruleRepository.findByWinnerMove(playerOneMove.name());
        for (Rule rule : winningRules) {
            if (rule.getLoserMove().equalsIgnoreCase(playerTwoMove.name())) {
                return GameResult.WIN;
            }
        }

        return GameResult.LOSS;
    }

    /**
     * Updates session scores based on the result of a completed round.
     */
    private void updateScores(GameSession session, GameResult result) {
        switch (result) {
            case WIN  -> session.setPlayerOneScore(session.getPlayerOneScore() + 1);
            case LOSS -> session.setPlayerTwoScore(session.getPlayerTwoScore() + 1);
            case TIE  -> { /* No score changes on a tie */ }
        }
    }

    // ── Rule seeding ───────────────────────────────────────────────────────

    /**
     * Seeds the Rule table with the three standard RPS win conditions.
     * Idempotent: will not insert duplicates if called multiple times.
     *
     * Design note: storing rules in the DB rather than hard-coding them allows
     * the game to be extended (e.g. Lizard, Spock) purely via data changes.
     */
    @Transactional
    public void initializeRules() {
        if (ruleRepository.count() > 0) {
            return; // Rules already seeded — nothing to do
        }
        ruleRepository.save(new Rule("ROCK",     "SCISSORS"));
        ruleRepository.save(new Rule("PAPER",    "ROCK"));
        ruleRepository.save(new Rule("SCISSORS", "PAPER"));
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private GameSession findSessionOrThrow(String sessionId) {
        return gameSessionRepository.findBySessionId(sessionId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Session not found: " + sessionId));
    }
}
