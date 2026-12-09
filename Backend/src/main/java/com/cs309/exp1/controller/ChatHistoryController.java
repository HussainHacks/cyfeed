package com.cs309.exp1.controller;

import com.cs309.exp1.model.ChatMessage;
import com.cs309.exp1.repository.ChatMessageRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * ChatHistoryController
 * 
 * REST controller exposing endpoints to fetch persisted chat message history.
 * Used by mobile (Volley) and web clients to pre-populate message lists before opening live sockets.
 */
@RestController
@RequestMapping("/chat")
public class ChatHistoryController {

    // Dependency injection of ChatMessageRepository
    @Autowired
    private ChatMessageRepository chatMessageRepository;

    /**
     * Retrieve complete chat history for a specified discussion group room.
     * 
     * Endpoint: GET /chat/history/{groupId}
     * 
     * @param groupId the unique ID of the group discussion room
     * @return HTTP 200 OK containing JSON array of serialized ChatMessage entities
     */
    @GetMapping("/history/{groupId}")
    public ResponseEntity<List<ChatMessage>> getGroupChatHistory(@PathVariable Long groupId) {
        // Fetch all messages for the specified group ordered chronologically
        List<ChatMessage> history = chatMessageRepository.findByGroupIdOrderBySentAtAsc(groupId);
        // Return 200 OK response with the history list
        return ResponseEntity.ok(history);
    }
}
