package com.student.support.dto;

/**
 * Request payload when a support agent claims or joins a customer session.
 */
public class AssignAgentRequest {

    private String agentName;

    public AssignAgentRequest() {
    }

    public AssignAgentRequest(String agentName) {
        this.agentName = agentName;
    }

    public String getAgentName() {
        return agentName;
    }

    public void setAgentName(String agentName) {
        this.agentName = agentName;
    }
}
