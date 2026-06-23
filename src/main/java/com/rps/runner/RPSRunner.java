package com.rps.runner;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * This runner class is obsolete as the application has been refactored into a REST API.
 * It remains empty to prevent compilation errors but should be removed in production.
 */
@Component
public class RPSRunner implements CommandLineRunner {

    @Override
    public void run(String... args) throws Exception {
        // Application now runs via HTTP endpoints, not CLI execution.
    }
}
