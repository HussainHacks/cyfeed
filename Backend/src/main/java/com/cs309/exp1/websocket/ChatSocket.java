package com.cs309.exp1.websocket;

import com.cs309.exp1.model.ChatMessage;
import com.cs309.exp1.repository.ChatMessageRepository;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;

import java.io.IOException;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ChatSocket
 * Real-time full-duplex WebSocket endpoint for group discussions.
 * 
 * URL Pattern: ws://<server>:8080/chat/{groupId}/{username}
 * 
 * Features:
 * - Room / Group Isolation: Messages broadcast only to users in the same groupId
 * - Direct Messaging (DM): "@targetUser <message>" routes privately within the group
 * - Chat Persistence: All messages are saved to MySQL via ChatMessageRepository
 * - Chat History: Automatically pushes previous messages to newly connected users
 */
@Controller
@ServerEndpoint(value = "/chat/{groupId}/{username}")
public class ChatSocket {

    private static final Logger logger = LoggerFactory.getLogger(ChatSocket.class);

    // Static repository reference for Spring-managed bean injection
    private static ChatMessageRepository chatMessageRepository;

    @Autowired
    public void setChatMessageRepository(ChatMessageRepository repo) {
        chatMessageRepository = repo;
    }

    // Thread-safe map tracking active sessions grouped by discussion room ID: groupId -> (Session -> username)
    private static final Map<Long, Map<Session, String>> groupSessionMap = new ConcurrentHashMap<>();

    // Thread-safe map tracking user lookup per room for Direct Messaging: groupId -> (username -> Session)
    private static final Map<Long, Map<String, Session>> groupUserSessionMap = new ConcurrentHashMap<>();

    // Quick reverse lookups for identifying session metadata during disconnection and messaging
    private static final Map<Session, Long> sessionGroupLookup = new ConcurrentHashMap<>();
    private static final Map<Session, String> sessionUserLookup = new ConcurrentHashMap<>();

    /**
     * Triggered when a new client initiates a WebSocket connection to a specific group.
     * 
     * @param session  the newly established WebSocket session
     * @param groupId  the discussion room identifier extracted from path parameter
     * @param username the connecting user's screen name
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("groupId") Long groupId, @PathParam("username") String username) throws IOException {
        logger.info("[WebSocket Open] User '{}' connecting to Group {}", username, groupId);

        // Register session into thread-safe group maps
        groupSessionMap.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>()).put(session, username);
        groupUserSessionMap.computeIfAbsent(groupId, k -> new ConcurrentHashMap<>()).put(username, session);
        sessionGroupLookup.put(session, groupId);
        sessionUserLookup.put(session, username);

        // 1. Send historical messages for this group room to the newly connected user
        if (chatMessageRepository != null) {
            List<ChatMessage> history = chatMessageRepository.findTop50ByGroupIdOrderBySentAtAsc(groupId);
            if (history != null && !history.isEmpty()) {
                session.getBasicRemote().sendText("[System]: --- Loading Chat History for Group " + groupId + " ---");
                for (ChatMessage msg : history) {
                    session.getBasicRemote().sendText("[" + msg.getUserName() + "]: " + msg.getContent());
                }
                session.getBasicRemote().sendText("[System]: --- End of History ---");
            }
        }

        // 2. Broadcast join notification to all users in this group
        String joinNotification = "[System]: " + username + " has joined Group " + groupId;
        broadcastToGroup(groupId, joinNotification);
    }

    /**
     * Triggered when a message is received from a connected client.
     * Evaluates message prefix to distinguish between Direct Messages (@username) and group broadcast.
     * Persists every broadcasted message into the MySQL database.
     * 
     * @param session the sender's active session
     * @param message the text payload sent by the client
     */
    @OnMessage
    public void onMessage(Session session, String message) throws IOException {
        Long groupId = sessionGroupLookup.get(session);
        String username = sessionUserLookup.get(session);

        if (groupId == null || username == null) {
            logger.warn("[WebSocket Message] Unknown session sent message: {}", message);
            return;
        }

        logger.info("[WebSocket Message] Group {} - User '{}': {}", groupId, username, message);

        // Direct Messaging syntax: "@targetUser <message>"
        if (message.startsWith("@")) {
            int spaceIndex = message.indexOf(' ');
            if (spaceIndex != -1) {
                String targetUsername = message.substring(1, spaceIndex).trim();
                String dmContent = message.substring(spaceIndex + 1).trim();

                // Locate the target recipient's active session within the current discussion group
                Map<String, Session> userMap = groupUserSessionMap.get(groupId);
                Session targetSession = (userMap != null) ? userMap.get(targetUsername) : null;

                // Deliver direct message privately to target recipient and confirm to sender
                if (targetSession != null && targetSession.isOpen()) {
                    String formattedDM = "[DM from " + username + "]: " + dmContent;
                    targetSession.getBasicRemote().sendText(formattedDM);
                    session.getBasicRemote().sendText("[DM to " + targetUsername + "]: " + dmContent);
                } else {
                    session.getBasicRemote().sendText("[System]: User '" + targetUsername + "' not found in this group.");
                }
                return;
            }
        }

        // Standard Group Broadcast: relay formatted message to all active participants in the room
        String formattedBroadcast = username + ": " + message;
        broadcastToGroup(groupId, formattedBroadcast);

        // Asynchronously persist message in database for chat history
        if (chatMessageRepository != null) {
            ChatMessage chatMessage = new ChatMessage(groupId, username, message, new Date());
            chatMessageRepository.save(chatMessage);
        }
    }

    /**
     * Triggered when a client connection is closed.
     * Cleans up session maps and notifies other members in the room.
     * 
     * @param session the disconnected WebSocket session
     */
    @OnClose
    public void onClose(Session session) throws IOException {
        // Retrieve and remove session references from reverse lookup maps
        Long groupId = sessionGroupLookup.remove(session);
        String username = sessionUserLookup.remove(session);

        if (groupId != null && username != null) {
            logger.info("[WebSocket Close] User '{}' disconnected from Group {}", username, groupId);

            // Remove session from the group session registry
            Map<Session, String> sessions = groupSessionMap.get(groupId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    groupSessionMap.remove(groupId);
                }
            }

            // Remove user from the group user map
            Map<String, Session> users = groupUserSessionMap.get(groupId);
            if (users != null) {
                users.remove(username);
                if (users.isEmpty()) {
                    groupUserSessionMap.remove(groupId);
                }
            }

            // Notify remaining group members that user disconnected
            broadcastToGroup(groupId, "[System]: " + username + " has left the chat");
        }
    }

    /**
     * Handles connection errors, network drops, or communication failures.
     * 
     * @param session   the affected session
     * @param throwable the cause of the error
     */
    @OnError
    public void onError(Session session, Throwable throwable) {
        String username = sessionUserLookup.get(session);
        logger.error("[WebSocket Error] User '{}': {}", username, throwable.getMessage());
    }

    /**
     * Broadcasts a message exclusively to users connected to the specified groupId.
     * 
     * @param groupId the discussion group room
     * @param message the message payload to transmit
     */
    private void broadcastToGroup(Long groupId, String message) {
        Map<Session, String> sessions = groupSessionMap.get(groupId);
        if (sessions == null || sessions.isEmpty()) {
            return;
        }

        // Synchronize on each active session to avoid concurrent writing collisions
        sessions.forEach((sess, user) -> {
            synchronized (sess) {
                if (sess.isOpen()) {
                    try {
                        sess.getBasicRemote().sendText(message);
                    } catch (IOException e) {
                        logger.error("Failed to send message to user '{}': {}", user, e.getMessage());
                    }
                }
            }
        });
    }
}
