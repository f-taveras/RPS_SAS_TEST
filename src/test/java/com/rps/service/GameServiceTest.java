package com.rps.service;

import com.rps.model.Rule;
import com.rps.repository.RuleRepository;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class GameServiceTest {

    @Autowired
    private GameService gameService;

    @Autowired
    private RuleRepository ruleRepository;

    @BeforeEach
    public void setUp() {
        ruleRepository.deleteAll();
        gameService.resetScores();
    }

    @Test
    public void testInitializeRules() {
        assertEquals(0, ruleRepository.count());
        gameService.initializeRules();
        assertEquals(3, ruleRepository.count());

        List<Rule> rules = ruleRepository.findAll();
        boolean hasRockScissors = false;
        boolean hasPaperRock = false;
        boolean hasScissorsPaper = false;

        for (Rule rule : rules) {
            if ("ROCK".equalsIgnoreCase(rule.getWinnerMove()) && "SCISSORS".equalsIgnoreCase(rule.getLoserMove())) {
                hasRockScissors = true;
            } else if ("PAPER".equalsIgnoreCase(rule.getWinnerMove()) && "ROCK".equalsIgnoreCase(rule.getLoserMove())) {
                hasPaperRock = true;
            } else if ("SCISSORS".equalsIgnoreCase(rule.getWinnerMove()) && "PAPER".equalsIgnoreCase(rule.getLoserMove())) {
                hasScissorsPaper = true;
            }
        }

        assertTrue(hasRockScissors, "Should contain ROCK beats SCISSORS rule");
        assertTrue(hasPaperRock, "Should contain PAPER beats ROCK rule");
        assertTrue(hasScissorsPaper, "Should contain SCISSORS beats PAPER rule");
    }

    @Test
    public void testGetComputerMove() {
        for (int i = 0; i < 100; i++) {
            String move = gameService.getComputerMove();
            assertTrue("ROCK".equals(move) || "PAPER".equals(move) || "SCISSORS".equals(move),
                    "Move should be ROCK, PAPER, or SCISSORS");
        }
    }

    @Test
    public void testPlayRoundTie() {
        gameService.initializeRules();

        String result = gameService.playRound("ROCK", "ROCK");
        assertEquals("Tie", result);

        result = gameService.playRound("PAPER", "PAPER");
        assertEquals("Tie", result);

        result = gameService.playRound("SCISSORS", "SCISSORS");
        assertEquals("Tie", result);
    }

    @Test
    public void testPlayRoundWinnerAndLoser() {
        gameService.initializeRules();

        // Player ROCK vs Computer SCISSORS -> Win
        assertEquals("Win", gameService.playRound("ROCK", "SCISSORS"));

        // Player ROCK vs Computer PAPER -> Loss
        assertEquals("Loss", gameService.playRound("ROCK", "PAPER"));

        // Case-insensitive checks
        assertEquals("Win", gameService.playRound("rock", "scissors"));
        assertEquals("Loss", gameService.playRound("rock", "paper"));
    }

    @Test
    public void testScoreTracking() {
        gameService.initializeRules();

        // Initial scores should be 0
        assertEquals("0", gameService.getPlayerScore());
        assertEquals("0", gameService.getComputerScore());

        // Win round
        gameService.playRound("ROCK", "SCISSORS");
        assertEquals("1", gameService.getPlayerScore());
        assertEquals("0", gameService.getComputerScore());

        // Loss round
        gameService.playRound("ROCK", "PAPER");
        assertEquals("1", gameService.getPlayerScore());
        assertEquals("1", gameService.getComputerScore());

        // Tie round - scores should not change
        gameService.playRound("ROCK", "ROCK");
        assertEquals("1", gameService.getPlayerScore());
        assertEquals("1", gameService.getComputerScore());
    }
}
