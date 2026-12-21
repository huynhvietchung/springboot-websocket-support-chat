package com.student.support.dto;

/**
 * Request payload when a customer initiates a new support chat session.
 */
public class StartSessionRequest {

    private String sessionId;
    private String customerName;
    private String topic;

    public StartSessionRequest() {
    }

    public StartSessionRequest(String sessionId, String customerName, String topic) {
        this.sessionId = sessionId;
        this.customerName = customerName;
        this.topic = topic;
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
}
