package com.cs309.exp1.repository;

import com.cs309.exp1.model.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * ChatMessageRepository
 * 
 * Spring Data JPA repository providing automated SQL query execution and database operations
 * for the {@link ChatMessage} entity in the MySQL database.
 * 
 * <p>Spring automatically generates query implementations based on method signatures.</p>
 */
@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /**
     * Retrieve all messages for a specific group ordered chronologically by sent timestamp.
     * 
     * @param groupId the unique ID of the discussion group room
     * @return a List of ChatMessage objects sorted in ascending chronological order
     */
    List<ChatMessage> findByGroupIdOrderBySentAtAsc(Long groupId);

    /**
     * Retrieve the last 50 messages for a specific group room for chat initialization.
     * Prevents over-fetching large historical chat logs when joining a room.
     * 
     * @param groupId the unique ID of the discussion group room
     * @return a List of up to 50 recent ChatMessage objects sorted chronologically
     */
    List<ChatMessage> findTop50ByGroupIdOrderBySentAtAsc(Long groupId);
}
