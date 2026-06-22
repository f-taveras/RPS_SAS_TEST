package com.rps.runner;

import com.rps.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Scanner;

@Component
@Profile("!test")
public class RPSRunner implements CommandLineRunner {

    private final GameService gameService;
    private final Scanner scanner = new Scanner(System.in);

    @Autowired
    public RPSRunner(GameService gameService) {
        this.gameService = gameService;
    }

    /**
     * Implements the CLI interaction loop.
     */
    @Override
    public void run(String... args) throws Exception {
        gameService.initializeRules();
        System.out.println("=========================================");
        System.out.println("  Welcome to Rock Paper Scissors!");
        System.out.println("=========================================");

        // Game loop
        while (true) {
            System.out.print("\nEnter your move (ROCK, PAPER, SCISSORS) or type 'quit' to exit: ");
            String input = scanner.nextLine().trim().toUpperCase();

            if ("QUIT".equals(input)) {
                break;
            }

            // Basic validation
            if (!"ROCK".equals(input) && !"PAPER".equals(input) && !"SCISSORS".equals(input)) {
                System.out.println("Invalid move. Please enter ROCK, PAPER, or SCISSORS.");
                continue;
            }

            String playerMove = input;
            String computerMove = gameService.getComputerMove();

            // Play the round and get the result
            String result = gameService.playRound(playerMove, computerMove);

            System.out.println("\n--- Round Result ---");
            System.out.printf("You chose: %s\n", playerMove);
            System.out.printf("Computer chose: %s\n", computerMove);
            System.out.printf("Outcome: %s!\n", result);

        }
        System.out.println("\n=========================================");
        System.out.println("Game Over! Thanks for playing.");
    }
}
