package com.rps.runner;

import com.rps.service.GameService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Runs once at application startup to seed the database with game rules.
 *
 * Using CommandLineRunner is idiomatic Spring Boot for startup tasks.
 * The initializeRules() call is idempotent — it checks if rules already
 * exist before inserting, so restarting the application is safe.
 */
@Component
public class RPSRunner implements CommandLineRunner {

    private final GameService gameService;

    @Autowired
    public RPSRunner(GameService gameService) {
        this.gameService = gameService;
    }

    @Override
    public void run(String... args) {
        gameService.initializeRules();
        System.out.println("✅ RPS rules initialized. Backend ready on http://localhost:8080");
    }
}
