package com.student.support.controller;

import com.student.support.dto.AssignAgentRequest;
import com.student.support.dto.StartSessionRequest;
import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import com.student.support.model.SessionStatus;
import com.student.support.model.SupportSession;
import com.student.support.service.SupportBotService;
import com.student.support.service.SupportChatService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

/**
 * Handles real-time STOMP WebSocket messages for customer support chat.
 */
@Controller
public class SupportChatController {

    private final SupportChatService supportChatService;
    private final SupportBotService supportBotService;
    private final SimpMessagingTemplate messagingTemplate;

    public SupportChatController(SupportChatService supportChatService,
                                 SupportBotService supportBotService,
                                 SimpMessagingTemplate messagingTemplate) {
        this.supportChatService = supportChatService;
        this.supportBotService = supportBotService;
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/chat.start")
    public void startSession(@Payload StartSessionRequest request, SimpMessageHeaderAccessor headerAccessor) {
        SupportSession session = supportChatService.createSession(
                request.getSessionId(),
                request.getCustomerName(),
                request.getTopic()
        );
        supportChatService.registerParticipant(
                headerAccessor.getSessionId(),
                session.getSessionId(),
                session.getCustomerName(),
                SenderRole.CUSTOMER
        );

        // Notify the customer's session topic with the initial welcome message
        if (!session.getMessages().isEmpty()) {
            messagingTemplate.convertAndSend(
                    "/topic/session." + session.getSessionId(),
                    session.getMessages().get(0)
            );
        }
        // Broadcast new waiting ticket to all connected support agents
        messagingTemplate.convertAndSend("/topic/support.queue", supportChatService.toSummary(session));
    }

    @MessageMapping("/chat.send/{sessionId}")
    public void sendMessage(@DestinationVariable String sessionId, @Payload ChatMessage message) {
        ChatMessage saved = supportChatService.addMessage(sessionId, message);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, saved);

        supportChatService.getSession(sessionId).ifPresent(session -> {
            // Auto-reply via SupportBot while waiting for a human agent to claim the session
            if (session.getStatus() == SessionStatus.WAITING && saved.getSenderRole() == SenderRole.CUSTOMER) {
                supportBotService.generateReply(sessionId, saved.getContent()).ifPresent(botReply -> {
                    supportChatService.addMessage(sessionId, botReply);
                    messagingTemplate.convertAndSend("/topic/session." + sessionId, botReply);
                });
            }
            messagingTemplate.convertAndSend("/topic/support.queue", supportChatService.toSummary(session));
        });
    }

    @MessageMapping("/chat.typing/{sessionId}")
    public void typingIndicator(@DestinationVariable String sessionId, @Payload ChatMessage message) {
        message.setSessionId(sessionId);
        message.setType(MessageType.TYPING);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, message);
    }

    @MessageMapping("/chat.agent.join/{sessionId}")
    public void agentJoin(@DestinationVariable String sessionId,
                          @Payload AssignAgentRequest request,
                          SimpMessageHeaderAccessor headerAccessor) {
        SupportSession session = supportChatService.assignAgent(sessionId, request.getAgentName());
        supportChatService.registerParticipant(
                headerAccessor.getSessionId(),
                sessionId,
                session.getAgentName(),
                SenderRole.AGENT
        );

        ChatMessage lastMsg = session.getMessages().get(session.getMessages().size() - 1);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, lastMsg);
        messagingTemplate.convertAndSend("/topic/support.queue", supportChatService.toSummary(session));
    }

    @MessageMapping("/chat.close/{sessionId}")
    public void closeSession(@DestinationVariable String sessionId, @Payload(required = false) ChatMessage payload) {
        String closedBy = (payload != null && payload.getSenderName() != null)
                ? payload.getSenderName()
                : "Nhân viên hỗ trợ";
        SupportSession session = supportChatService.closeSession(sessionId, closedBy);

        ChatMessage lastMsg = session.getMessages().get(session.getMessages().size() - 1);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, lastMsg);
        messagingTemplate.convertAndSend("/topic/support.queue", supportChatService.toSummary(session));
    }
}
