package com.student.support.listener;

import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import com.student.support.model.SessionStatus;
import com.student.support.service.SupportChatService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/**
 * Listens to WebSocket STOMP lifecycle events to track connections and notify chat rooms on disconnect.
 */
@Component
public class WebSocketEventListener {

    private static final Logger log = LoggerFactory.getLogger(WebSocketEventListener.class);

    private final SimpMessagingTemplate messagingTemplate;
    private final SupportChatService supportChatService;

    public WebSocketEventListener(SimpMessagingTemplate messagingTemplate, SupportChatService supportChatService) {
        this.messagingTemplate = messagingTemplate;
        this.supportChatService = supportChatService;
    }

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        log.info("New WebSocket STOMP connection established: wsSessionId={}", accessor.getSessionId());
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String wsSessionId = accessor.getSessionId();
        log.info("WebSocket STOMP disconnected: wsSessionId={}", wsSessionId);

        supportChatService.unregisterParticipant(wsSessionId).ifPresent(participant ->
                supportChatService.getSession(participant.supportSessionId()).ifPresent(session -> {
                    if (session.getStatus() != SessionStatus.CLOSED) {
                        ChatMessage leaveMessage = new ChatMessage(
                                participant.supportSessionId(),
                                "Hệ thống",
                                SenderRole.SYSTEM,
                                participant.participantName() + " đã mất kết nối.",
                                MessageType.LEAVE
                        );
                        session.addMessage(leaveMessage);
                        messagingTemplate.convertAndSend(
                                "/topic/session." + participant.supportSessionId(),
                                leaveMessage
                        );
                    }
                })
        );
    }
}
