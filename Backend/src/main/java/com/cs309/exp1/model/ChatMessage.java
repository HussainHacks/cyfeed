package com.cs309.exp1.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import java.util.Date;

/**
 * ChatMessage Entity
 * Represents a persistent chat message belonging to a specific discussion group room.
 * Mapped to the 'chat_messages' table in MySQL.
 */
@Entity
@Table(name = "chat_messages")
public class ChatMessage {

    // Auto-generated primary key identifier for the message record
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Numerical identifier linking this message to its discussion group room
    @Column(nullable = false)
    private Long groupId;

    // Username of the message author / sender
    @Column(nullable = false)
    private String userName;

    // Body content of the chat message (TEXT column type for longer messages)
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    // Timestamp indicating when the message was recorded
    @Temporal(TemporalType.TIMESTAMP)
    @Column(name = "sent_at", nullable = false)
    private Date sentAt;

    // Default no-argument constructor initializing sentAt timestamp
    public ChatMessage() {
        this.sentAt = new Date();
    }

    // Convenience constructor for creating a message with current timestamp
    public ChatMessage(Long groupId, String userName, String content) {
        this.groupId = groupId;
        this.userName = userName;
        this.content = content;
        this.sentAt = new Date();
    }

    // Full constructor accepting custom timestamp
    public ChatMessage(Long groupId, String userName, String content, Date sentAt) {
        this.groupId = groupId;
        this.userName = userName;
        this.content = content;
        this.sentAt = (sentAt != null) ? sentAt : new Date();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getGroupId() {
        return groupId;
    }

    public void setGroupId(Long groupId) {
        this.groupId = groupId;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Date getSentAt() {
        return sentAt;
    }

    public void setSentAt(Date sentAt) {
        this.sentAt = sentAt;
    }

    @Override
    public String toString() {
        return "ChatMessage{" +
                "id=" + id +
                ", groupId=" + groupId +
                ", userName='" + userName + '\'' +
                ", content='" + content + '\'' +
                ", sentAt=" + sentAt +
                '}';
    }
}
