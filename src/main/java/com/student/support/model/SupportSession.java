package com.student.support.model;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Represents a customer support conversation between a customer and a support agent.
 */
public class SupportSession {

    private String sessionId;
    private String customerName;
    private String topic;
    private String agentName;
    private SessionStatus status;
    private Instant createdAt;
    private Instant closedAt;
    private final List<ChatMessage> messages = new CopyOnWriteArrayList<>();

    public SupportSession() {
        this.createdAt = Instant.now();
        this.status = SessionStatus.WAITING;
    }

    public SupportSession(String sessionId, String customerName, String topic) {
        this();
        this.sessionId = sessionId;
        this.customerName = customerName;
        this.topic = topic;
    }

    public void addMessage(ChatMessage message) {
        this.messages.add(message);
    }

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getAgentName() {
        return agentName;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }
}
