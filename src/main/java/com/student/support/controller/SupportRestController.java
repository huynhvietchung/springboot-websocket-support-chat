package com.student.support.controller;

import com.student.support.dto.AssignAgentRequest;
import com.student.support.dto.SessionSummaryDto;
import com.student.support.dto.StartSessionRequest;
import com.student.support.model.ChatMessage;
import com.student.support.model.SupportSession;
import com.student.support.service.SupportChatService;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for querying support sessions, loading message history, and managing ticket lifecycle.
 */
@RestController
@RequestMapping("/api/sessions")
public class SupportRestController {

    private final SupportChatService supportChatService;
    private final SimpMessagingTemplate messagingTemplate;

    public SupportRestController(SupportChatService supportChatService, SimpMessagingTemplate messagingTemplate) {
        this.supportChatService = supportChatService;
        this.messagingTemplate = messagingTemplate;
    }

    @GetMapping
    public List<SessionSummaryDto> listSessions() {
        return supportChatService.getAllSessions();
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<SupportSession> getSession(@PathVariable String sessionId) {
        return supportChatService.getSession(sessionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{sessionId}/messages")
    public ResponseEntity<List<ChatMessage>> getSessionMessages(@PathVariable String sessionId) {
        if (supportChatService.getSession(sessionId).isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(supportChatService.getMessages(sessionId));
    }

    @PostMapping
    public ResponseEntity<SessionSummaryDto> createSession(@RequestBody StartSessionRequest request) {
        SupportSession session = supportChatService.createSession(
                request.getSessionId(),
                request.getCustomerName(),
                request.getTopic()
        );
        SessionSummaryDto summary = supportChatService.toSummary(session);
        messagingTemplate.convertAndSend("/topic/support.queue", summary);
        return ResponseEntity.ok(summary);
    }

    @PostMapping("/{sessionId}/assign")
    public ResponseEntity<SessionSummaryDto> assignAgent(@PathVariable String sessionId,
                                                         @RequestBody AssignAgentRequest request) {
        SupportSession session = supportChatService.assignAgent(sessionId, request.getAgentName());
        ChatMessage lastMsg = session.getMessages().get(session.getMessages().size() - 1);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, lastMsg);
        SessionSummaryDto summary = supportChatService.toSummary(session);
        messagingTemplate.convertAndSend("/topic/support.queue", summary);
        return ResponseEntity.ok(summary);
    }

    @PostMapping("/{sessionId}/close")
    public ResponseEntity<SessionSummaryDto> closeSession(@PathVariable String sessionId,
                                                          @RequestParam(defaultValue = "Nhân viên hỗ trợ") String closedBy) {
        SupportSession session = supportChatService.closeSession(sessionId, closedBy);
        ChatMessage lastMsg = session.getMessages().get(session.getMessages().size() - 1);
        messagingTemplate.convertAndSend("/topic/session." + sessionId, lastMsg);
        SessionSummaryDto summary = supportChatService.toSummary(session);
        messagingTemplate.convertAndSend("/topic/support.queue", summary);
        return ResponseEntity.ok(summary);
    }
}
