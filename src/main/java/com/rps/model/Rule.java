package com.rps.model;

import jakarta.persistence.*;

@Entity
@Table(name = "rules")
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

    // Default constructor required by JPA/Hibernate
    public Rule() {}

    // Constructor for easy initialization of rules
    public Rule(String winnerMove, String loserMove) {
        this.winnerMove = winnerMove;
        this.loserMove = loserMove;
    }

    // Getters and Setters (Explicitly defined to resolve compilation errors)

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getWinnerMove() {
        return winnerMove;
    }

    public void setWinnerMove(String winnerMove) {
        this.winnerMove = winnerMove;
    }

    public String getLoserMove() {
        return loserMove;
    }

    public void setLoserMove(String loserMove) {
        this.loserMove = loserMove;
    }
}
