package com.rps.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "rules")
@Data
public class Rule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The winning move (e.g., ROCK) */
    @Column(nullable = false)
    private String winnerMove;

    /** The losing move (e.g., SCISSORS) */
    @Column(nullable = false)
    private String loserMove;

    /** The move that beats the loser move (e.g., ROCK) */
    @Column(nullable = false)
    private String beatingMove;

    // Constructor for easy initialization of rules
    public Rule() {}

    public Rule(String winnerMove, String loserMove, String beatingMove) {
        this.winnerMove = winnerMove;
        this.loserMove = loserMove;
        this.beatingMove = beatingMove;
    }
}
