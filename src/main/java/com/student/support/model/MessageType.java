package com.student.support.model;

/**
 * Represents the type of WebSocket STOMP message exchanged in a support session.
 */
public enum MessageType {
    CHAT,
    JOIN,
    LEAVE,
    TYPING,
    ASSIGN,
    SYSTEM,
    CLOSE
}
