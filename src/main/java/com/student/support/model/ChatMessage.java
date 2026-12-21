package com.student.support.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload transferred over STOMP WebSocket destinations and stored in session history.
 */
public class ChatMessage {

    private String id;
    private String sessionId;
    private String senderName;
    private SenderRole senderRole;
    private String content;
    private MessageType type;
    private Instant timestamp;

    public ChatMessage() {
        this.id = UUID.randomUUID().toString();
        this.timestamp = Instant.now();
    }

    public ChatMessage(String sessionId, String senderName, SenderRole senderRole, String content, MessageType type) {
        this();
        this.sessionId = sessionId;
        this.senderName = senderName;
        this.senderRole = senderRole;
        this.content = content;
        this.type = type;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public SenderRole getSenderRole() {
        return senderRole;
    }

    public void setSenderRole(SenderRole senderRole) {
        this.senderRole = senderRole;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public MessageType getType() {
        return type;
    }

    public void setType(MessageType type) {
        this.type = type;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
