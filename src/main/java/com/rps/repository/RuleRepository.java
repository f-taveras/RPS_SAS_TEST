package com.rps.repository;

import com.rps.model.Rule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository for the Rule table.
 *
 * The Rule table is the source-of-truth for game win conditions.
 * Each row encodes "winnerMove beats loserMove" (e.g. ROCK beats SCISSORS).
 * Storing rules in the DB makes it trivial to extend to Rock-Paper-Scissors-
 * Lizard-Spock without touching service code.
 */
@Repository
public interface RuleRepository extends JpaRepository<Rule, Long> {

    /**
     * Finds all winning rules for a given move.
     * E.g. findByWinnerMove("ROCK") returns the rule "ROCK beats SCISSORS".
     */
    List<Rule> findByWinnerMove(String winnerMove);
}
