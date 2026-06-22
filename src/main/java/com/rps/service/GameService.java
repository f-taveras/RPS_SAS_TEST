package com.rps.service;

import com.rps.model.Rule;
import com.rps.repository.RuleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Random;

@Service
public class GameService {

    private final RuleRepository ruleRepository;
    private final Random random = new Random();

    // Simple session score tracking (can be replaced by a dedicated Score entity/service)
    private int playerScore = 0;
    private int computerScore = 0;

    @Autowired
    public GameService(RuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    /**
     * Initializes the database with core rules if none exist.
     */
    @Transactional
    public void initializeRules() {
        if (ruleRepository.count() == 0) {
            // Rock beats Scissors
            Rule r1 = new Rule();
            r1.setWinnerMove("ROCK");
            r1.setLoserMove("SCISSORS");
            r1.setBeatingMove("ROCK");

            // Paper beats Rock
            Rule r2 = new Rule();
            r2.setWinnerMove("PAPER");
            r2.setLoserMove("ROCK");
            r2.setBeatingMove("PAPER");

            // Scissors beats Paper
            Rule r3 = new Rule();
            r3.setWinnerMove("SCISSORS");
            r3.setLoserMove("PAPER");
            r3.setBeatingMove("SCISSORS");

            ruleRepository.save(r1);
            ruleRepository.save(r2);
            ruleRepository.save(r3);
        }
    }

    /**
     * Gets a random move for the computer (ROCK, PAPER, or SCISSORS).
     */
    public String getComputerMove() {
        String[] moves = {"ROCK", "PAPER", "SCISSORS"};
        return moves[random.nextInt(moves.length)];
    }

    /**
     * Determines the winner and updates scores based on the rules loaded from DB.
     * @param playerMove The move made by the player.
     * @param computerMove The move made by the computer.
     * @return A string describing the outcome (Win, Loss, Tie).
     */
    public String playRound(String playerMove, String computerMove) {
        // Check for a tie first
        if (playerMove.equalsIgnoreCase(computerMove)) {
            System.out.println("It's a TIE!");
            return "Tie";
        }

        // Use the rules loaded from the database to determine the winner
        List<Rule> rules = ruleRepository.findAll();
        String result = "";

        for (Rule rule : rules) {
            // Check if the player's move is the winning move defined by a rule
            if (playerMove.equalsIgnoreCase(rule.getWinnerMove()) && computerMove.equalsIgnoreCase(rule.getLoserMove())) {
                result = "Win";
                break;
            }
            // Check if the player's move is the losing move defined by a rule
            else if (playerMove.equalsIgnoreCase(rule.getLoserMove()) && computerMove.equalsIgnoreCase(rule.getWinnerMove())) {
                result = "Loss";
                break;
            }
        }

        updateScore(result);
        return result;
    }

    /**
     * Updates the internal session score tracking.
     */
    private void updateScore(String result) {
        if ("Win".equalsIgnoreCase(result)) {
            playerScore++;
        } else if ("Loss".equalsIgnoreCase(result)) {
            computerScore++;
        }
        // If Tie, scores remain unchanged

        System.out.printf("\n--- Current Score: Player %d | Computer %d ---\n", playerScore, computerScore);
    }

    public String getPlayerScore() {
        return String.valueOf(playerScore);
    }

    public String getComputerScore() {
        return String.valueOf(computerScore);
    }
}
