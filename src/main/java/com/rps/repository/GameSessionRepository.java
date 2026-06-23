package com.rps.repository;

import com.rps.model.GameSession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * Repository for managing GameSession entities.
 */
public interface GameSessionRepository extends JpaRepository<GameSession, Long> {

    /**
     * Finds a session by its unique client-facing ID.
     * @param sessionId The unique identifier.
     * @return Optional containing the GameSession if found.
     */
    Optional<GameSession> findBySessionId(String sessionId);
}
