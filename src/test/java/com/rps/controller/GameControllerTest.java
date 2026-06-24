package com.rps.controller;

import com.rps.model.GameSession;
import com.rps.model.Move;
import com.rps.repository.GameSessionRepository;
import com.rps.repository.RuleRepository;
import com.rps.service.GameService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HTTP-layer integration tests for GameController.
 *
 * Uses @SpringBootTest(RANDOM_PORT) + TestRestTemplate to send real HTTP
 * requests through the full Spring MVC stack against an in-memory H2 database.
 *
 * Note: @Transactional does NOT roll back in random-port tests (different
 * thread). Instead, we clean up manually in @BeforeEach.
 *
 * Test coverage:
 *   - POST /api/game/create
 *   - POST /api/game/{id}/join
 *   - GET  /api/game/{id}/state
 *   - POST /api/game/{id}/move
 *   - POST /api/game/{id}/ready (all guard conditions)
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public class GameControllerTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private GameService gameService;

    @Autowired
    private GameSessionRepository gameSessionRepository;

    @Autowired
    private RuleRepository ruleRepository;

    @BeforeEach
    public void setUp() {
        gameSessionRepository.deleteAll();
        ruleRepository.deleteAll();
        gameService.initializeRules();
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private String url(String path) {
        return "http://localhost:" + port + "/api/game" + path;
    }

    private HttpEntity<Map<String, String>> json(Map<String, String> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }

    /** Creates a session and returns the full GameSession response body. */
    private GameSession createSession(String playerName) {
        ResponseEntity<GameSession> response = restTemplate.postForEntity(
            url("/create"), json(Map.of("playerName", playerName)), GameSession.class);
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        return response.getBody();
    }

    /** Joins a session and returns the response entity. */
    private ResponseEntity<GameSession> joinSession(String sessionId, String playerName) {
        return restTemplate.postForEntity(
            url("/" + sessionId + "/join"), json(Map.of("playerName", playerName)), GameSession.class);
    }

    /** Submits a move and returns the response entity. */
    private ResponseEntity<GameSession> submitMove(String sessionId, String playerName, String move) {
        return restTemplate.postForEntity(
            url("/" + sessionId + "/move"),
            json(Map.of("playerName", playerName, "move", move)),
            GameSession.class);
    }

    /** Calls /ready for a given player and returns the response entity. */
    private ResponseEntity<GameSession> markReady(String sessionId, String playerName) {
        return restTemplate.postForEntity(
            url("/" + sessionId + "/ready"), json(Map.of("playerName", playerName)), GameSession.class);
    }

    // ── POST /create ───────────────────────────────────────────────────────────

    @Test
    public void testCreateEndpoint_returnsCreated() {
        ResponseEntity<GameSession> response = restTemplate.postForEntity(
            url("/create"), json(Map.of("playerName", "Alice")), GameSession.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Alice", response.getBody().getPlayerOne());
        assertNotNull(response.getBody().getSessionId());
    }

    @Test
    public void testCreateEndpoint_missingNameReturns400() {
        ResponseEntity<String> response = restTemplate.postForEntity(
            url("/create"), json(Map.of()), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    // ── POST /join ─────────────────────────────────────────────────────────────

    @Test
    public void testJoinEndpoint_returnsOkAndActivatesSession() {
        GameSession session = createSession("Alice");

        ResponseEntity<GameSession> response = joinSession(session.getSessionId(), "Bob");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Bob", response.getBody().getPlayerTwo());
        assertEquals("ACTIVE", response.getBody().getStatus().name());
    }

    @Test
    public void testJoinEndpoint_notFoundReturns404() {
        ResponseEntity<String> response = restTemplate.postForEntity(
            url("/nonexistent/join"), json(Map.of("playerName", "Bob")), String.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // ── GET /state ─────────────────────────────────────────────────────────────

    @Test
    public void testStateEndpoint_returnsSession() {
        GameSession session = createSession("Alice");

        ResponseEntity<GameSession> response = restTemplate.getForEntity(
            url("/" + session.getSessionId() + "/state"), GameSession.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Alice", response.getBody().getPlayerOne());
    }

    @Test
    public void testStateEndpoint_notFoundReturns404() {
        ResponseEntity<String> response = restTemplate.getForEntity(
            url("/nonexistent/state"), String.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    // ── POST /ready ────────────────────────────────────────────────────────────

    @Test
    public void testReadyEndpoint_firstPlayerReturns200WithResultStillPresent() {
        GameSession session = createSession("Alice");
        joinSession(session.getSessionId(), "Bob");
        String id = session.getSessionId();

        submitMove(id, "Alice", "ROCK");
        submitMove(id, "Bob",   "SCISSORS");

        // Only Alice marks ready
        ResponseEntity<GameSession> response = markReady(id, "Alice");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        // Round must NOT have reset — Bob hasn't clicked ready
        assertNotNull(response.getBody().getLastResult(),
            "lastResult must remain visible until both players are ready");
        assertTrue(response.getBody().isPlayerOneReady(),
            "playerOneReady must be true after Alice marks ready");
        assertFalse(response.getBody().isPlayerTwoReady(),
            "playerTwoReady must still be false");
    }

    @Test
    public void testReadyEndpoint_bothPlayersReturns200AndResetsRound() {
        GameSession session = createSession("Alice");
        joinSession(session.getSessionId(), "Bob");
        String id = session.getSessionId();

        submitMove(id, "Alice", "ROCK");
        submitMove(id, "Bob",   "SCISSORS");
        markReady(id, "Alice");

        // Bob marks ready — should trigger reset
        ResponseEntity<GameSession> response = markReady(id, "Bob");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNull(response.getBody().getLastResult(),
            "lastResult must be null after both players mark ready");
        assertNull(response.getBody().getPlayerOneMove(),
            "Moves must be cleared after reset");
        assertNull(response.getBody().getPlayerTwoMove(),
            "Moves must be cleared after reset");
        assertFalse(response.getBody().isPlayerOneReady(), "Ready flags must reset");
        assertFalse(response.getBody().isPlayerTwoReady(), "Ready flags must reset");
    }

    @Test
    public void testReadyEndpoint_unknownPlayerReturns400() {
        GameSession session = createSession("Alice");
        joinSession(session.getSessionId(), "Bob");
        String id = session.getSessionId();

        submitMove(id, "Alice", "ROCK");
        submitMove(id, "Bob",   "SCISSORS");

        ResponseEntity<String> response = restTemplate.postForEntity(
            url("/" + id + "/ready"), json(Map.of("playerName", "Charlie")), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }

    @Test
    public void testReadyEndpoint_beforeRoundCompleteReturns409() {
        GameSession session = createSession("Alice");
        joinSession(session.getSessionId(), "Bob");
        String id = session.getSessionId();

        // No moves submitted yet — calling ready must return 409 Conflict
        ResponseEntity<String> response = restTemplate.postForEntity(
            url("/" + id + "/ready"), json(Map.of("playerName", "Alice")), String.class);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
    }

    @Test
    public void testReadyEndpoint_missingPlayerNameReturns400() {
        GameSession session = createSession("Alice");
        joinSession(session.getSessionId(), "Bob");

        ResponseEntity<String> response = restTemplate.postForEntity(
            url("/" + session.getSessionId() + "/ready"), json(Map.of()), String.class);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}
