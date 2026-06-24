package com.rps.service;

import com.rps.model.*;
import com.rps.repository.GameSessionRepository;
import com.rps.repository.RuleRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for GameService.
 *
 * @SpringBootTest loads the full application context, giving us a real DB
 * (H2 in-memory via test profile) and real JPA repositories.
 *
 * @Transactional on the class rolls back all DB changes after each test,
 * keeping tests isolated without manual cleanup.
 *
 * These tests are written to be readable in an interview setting:
 *  - Each test verifies one clear behavior
 *  - Descriptive method names act as living documentation
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class GameServiceTest {

    @Autowired
    private GameService gameService;

    @Autowired
    private RuleRepository ruleRepository;

    @Autowired
    private GameSessionRepository gameSessionRepository;

    @BeforeEach
    public void setUp() {
        // Start each test with a clean slate
        gameSessionRepository.deleteAll();
        ruleRepository.deleteAll();
    }

    // ── Rule initialization ────────────────────────────────────────────────

    @Test
    public void testInitializeRules_seedsThreeStandardRules() {
        assertEquals(0, ruleRepository.count(), "Should start with no rules");

        gameService.initializeRules();

        assertEquals(3, ruleRepository.count(), "Should have exactly 3 RPS rules");

        List<Rule> rules = ruleRepository.findAll();
        boolean hasRockBeatsScissors  = false;
        boolean hasPaperBeatsRock     = false;
        boolean hasScissorsBeatsPaper = false;

        for (Rule rule : rules) {
            if ("ROCK".equalsIgnoreCase(rule.getWinnerMove())     && "SCISSORS".equalsIgnoreCase(rule.getLoserMove())) hasRockBeatsScissors  = true;
            if ("PAPER".equalsIgnoreCase(rule.getWinnerMove())    && "ROCK".equalsIgnoreCase(rule.getLoserMove()))     hasPaperBeatsRock     = true;
            if ("SCISSORS".equalsIgnoreCase(rule.getWinnerMove()) && "PAPER".equalsIgnoreCase(rule.getLoserMove()))    hasScissorsBeatsPaper = true;
        }

        assertTrue(hasRockBeatsScissors,  "Missing rule: ROCK beats SCISSORS");
        assertTrue(hasPaperBeatsRock,     "Missing rule: PAPER beats ROCK");
        assertTrue(hasScissorsBeatsPaper, "Missing rule: SCISSORS beats PAPER");
    }

    @Test
    public void testInitializeRules_isIdempotent() {
        // Calling initializeRules twice should not create duplicate rules
        gameService.initializeRules();
        gameService.initializeRules();

        assertEquals(3, ruleRepository.count(), "Rules should not be duplicated on repeated calls");
    }

    // ── Session creation ───────────────────────────────────────────────────

    @Test
    public void testCreateSession_returnsSessionWithCorrectInitialState() {
        GameSession session = gameService.createSession("Alice");

        assertNotNull(session.getSessionId(), "Session ID should be generated");
        assertEquals("Alice", session.getPlayerOne());
        assertNull(session.getPlayerTwo(), "Player two should be null until joined");
        assertEquals(GameSessionStatus.WAITING, session.getStatus());
        assertEquals(0, session.getPlayerOneScore());
        assertEquals(0, session.getPlayerTwoScore());
        assertNull(session.getPlayerOneMove());
        assertNull(session.getPlayerTwoMove());
        assertNull(session.getLastResult());
    }

    // ── Session joining ────────────────────────────────────────────────────

    @Test
    public void testJoinSession_setsPlayerTwoAndActivatesSession() {
        GameSession session = gameService.createSession("Alice");
        String sessionId = session.getSessionId();

        GameSession joined = gameService.joinSession(sessionId, "Bob");

        assertEquals("Bob", joined.getPlayerTwo());
        assertEquals(GameSessionStatus.ACTIVE, joined.getStatus());
    }

    @Test
    public void testJoinSession_throwsWhenSessionNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> gameService.joinSession("non-existent-id", "Bob"));
    }

    // ── Single-player game logic ───────────────────────────────────────────

    @Test
    public void testSinglePlayerMove_computerMoveIsAlwaysValid() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");

        // submitSinglePlayerMove resets moves internally before each round,
        // so no explicit reset call is needed between rounds.
        for (int i = 0; i < 20; i++) {
            session = gameService.submitSinglePlayerMove(session.getSessionId(), Move.ROCK);
            assertNotNull(session.getPlayerTwoMove(), "Computer move should never be null");
        }
    }

    @Test
    public void testSinglePlayerMove_rockBeatsScissors() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");

        // We can't control the computer's move in a real test, so we test
        // the calculateWinner logic indirectly by using submitMove (multiplayer)
        // with known moves instead.
        // This test verifies the overall single-player flow works end-to-end.
        GameSession result = gameService.submitSinglePlayerMove(session.getSessionId(), Move.ROCK);

        assertNotNull(result.getLastResult(), "A result should be determined after both moves");
        assertNotNull(result.getPlayerOneMove(), "Player move should be persisted");
        assertNotNull(result.getPlayerTwoMove(), "Computer move should be persisted");
    }

    @Test
    public void testMultiplayerMoves_resolvesRoundWhenBothSubmit() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");
        gameService.joinSession(session.getSessionId(), "Bob");

        // Alice submits — round not resolved yet
        GameSession afterAlice = gameService.submitMove(session.getSessionId(), "Alice", Move.ROCK);
        assertNull(afterAlice.getLastResult(), "Round should not resolve until both players submit");

        // Bob submits SCISSORS — Alice (ROCK) should win
        GameSession afterBob = gameService.submitMove(session.getSessionId(), "Bob", Move.SCISSORS);
        assertEquals(GameResult.WIN, afterBob.getLastResult(), "ROCK beats SCISSORS → Alice wins");
        assertEquals(1, afterBob.getPlayerOneScore(), "Alice score should be 1");
        assertEquals(0, afterBob.getPlayerTwoScore(), "Bob score should be 0");
    }

    @Test
    public void testMultiplayerMoves_tieDoesNotChangeScores() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");
        gameService.joinSession(session.getSessionId(), "Bob");

        gameService.submitMove(session.getSessionId(), "Alice", Move.PAPER);
        GameSession result = gameService.submitMove(session.getSessionId(), "Bob", Move.PAPER);

        assertEquals(GameResult.TIE, result.getLastResult());
        assertEquals(0, result.getPlayerOneScore(), "Scores unchanged on tie");
        assertEquals(0, result.getPlayerTwoScore(), "Scores unchanged on tie");
    }

    // ── Computer move ──────────────────────────────────────────────────────

    @Test
    public void testGetComputerMove_alwaysReturnsValidMove() {
        for (int i = 0; i < 100; i++) {
            Move move = gameService.getComputerMove();
            assertNotNull(move);
            // Verify it's one of the valid enum values
            assertTrue(
                move == Move.ROCK || move == Move.PAPER || move == Move.SCISSORS,
                "Computer move must be ROCK, PAPER, or SCISSORS"
            );
        }
    }

    // ── Ready-up / next-round sync ─────────────────────────────────────────

    /**
     * Helper: creates an active session and completes one round (ROCK vs SCISSORS).
     * Returns the session after the round so tests can start from a known state.
     */
    private GameSession createAndCompleteRound(String p1, String p2) {
        gameService.initializeRules();
        GameSession session = gameService.createSession(p1);
        gameService.joinSession(session.getSessionId(), p2);
        gameService.submitMove(session.getSessionId(), p1, Move.ROCK);
        return gameService.submitMove(session.getSessionId(), p2, Move.SCISSORS);
    }

    @Test
    public void testMarkReady_firstPlayerDoesNotResetRound() {
        GameSession after = createAndCompleteRound("Alice", "Bob");
        String id = after.getSessionId();

        // Only Alice marks ready — round must NOT reset yet
        GameSession result = gameService.markReady(id, "Alice");

        assertNotNull(result.getLastResult(),   "Result should still be visible");
        assertTrue(result.isPlayerOneReady(),   "Alice should be marked ready");
        assertFalse(result.isPlayerTwoReady(),  "Bob should not be ready yet");
        assertNotNull(result.getPlayerOneMove(), "Moves should remain until both ready");
    }

    @Test
    public void testMarkReady_bothPlayersReadyResetsRound() {
        GameSession after = createAndCompleteRound("Alice", "Bob");
        String id = after.getSessionId();

        gameService.markReady(id, "Alice");
        GameSession result = gameService.markReady(id, "Bob");

        assertNull(result.getLastResult(),    "lastResult must be null after reset");
        assertNull(result.getPlayerOneMove(), "playerOneMove must be cleared");
        assertNull(result.getPlayerTwoMove(), "playerTwoMove must be cleared");
        assertFalse(result.isPlayerOneReady(), "playerOneReady flag must reset");
        assertFalse(result.isPlayerTwoReady(), "playerTwoReady flag must reset");
    }

    @Test
    public void testMarkReady_scoresArePreservedAfterReset() {
        GameSession after = createAndCompleteRound("Alice", "Bob");
        String id = after.getSessionId();
        int aliceScore = after.getPlayerOneScore();
        int bobScore   = after.getPlayerTwoScore();

        gameService.markReady(id, "Alice");
        GameSession result = gameService.markReady(id, "Bob");

        assertEquals(aliceScore, result.getPlayerOneScore(), "Alice score must be preserved");
        assertEquals(bobScore,   result.getPlayerTwoScore(), "Bob score must be preserved");
    }

    @Test
    public void testMarkReady_throwsWhenRoundNotComplete() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");
        gameService.joinSession(session.getSessionId(), "Bob");
        // No moves submitted — lastResult is still null

        assertThrows(IllegalStateException.class,
            () -> gameService.markReady(session.getSessionId(), "Alice"),
            "markReady before a round ends must throw");
    }

    @Test
    public void testMarkReady_throwsWhenPlayerNotInSession() {
        GameSession after = createAndCompleteRound("Alice", "Bob");

        assertThrows(IllegalArgumentException.class,
            () -> gameService.markReady(after.getSessionId(), "Charlie"),
            "Unknown player name must throw");
    }

    @Test
    public void testMarkReady_secondReadyBySamePlayerIsIdempotent() {
        GameSession after = createAndCompleteRound("Alice", "Bob");
        String id = after.getSessionId();

        gameService.markReady(id, "Alice");
        // Alice calls ready again before Bob — must not throw or corrupt state
        GameSession result = assertDoesNotThrow(
            () -> gameService.markReady(id, "Alice"));

        assertNotNull(result.getLastResult(), "Round must still be active (Bob not ready)");
        assertTrue(result.isPlayerOneReady(), "Alice must still be ready");
        assertFalse(result.isPlayerTwoReady(), "Bob must still be not ready");
    }

    @Test
    public void testMarkReady_multipleRoundsFlowCorrectly() {
        gameService.initializeRules();
        GameSession session = gameService.createSession("Alice");
        gameService.joinSession(session.getSessionId(), "Bob");
        String id = session.getSessionId();

        // Round 1 — Alice wins (ROCK beats SCISSORS)
        gameService.submitMove(id, "Alice", Move.ROCK);
        gameService.submitMove(id, "Bob",   Move.SCISSORS);
        gameService.markReady(id, "Alice");
        GameSession afterRound1 = gameService.markReady(id, "Bob");

        assertNull(afterRound1.getLastResult(), "Round 1 should be reset after both ready");
        assertEquals(1, afterRound1.getPlayerOneScore(), "Alice should have 1 win");
        assertEquals(0, afterRound1.getPlayerTwoScore(), "Bob should have 0 wins");

        // Round 2 — Bob wins (ROCK beats SCISSORS)
        gameService.submitMove(id, "Alice", Move.SCISSORS);
        gameService.submitMove(id, "Bob",   Move.ROCK);
        gameService.markReady(id, "Alice");
        GameSession afterRound2 = gameService.markReady(id, "Bob");

        assertNull(afterRound2.getLastResult(), "Round 2 should be reset after both ready");
        assertEquals(1, afterRound2.getPlayerOneScore(), "Alice score unchanged from round 1");
        assertEquals(1, afterRound2.getPlayerTwoScore(), "Bob won round 2");
    }
}
