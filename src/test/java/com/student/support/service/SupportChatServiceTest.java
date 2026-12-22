package com.student.support.service;

import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import com.student.support.model.SessionStatus;
import com.student.support.model.SupportSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SupportChatServiceTest {

    private SupportChatService service;

    @BeforeEach
    void setUp() {
        service = new SupportChatService();
    }

    @Test
    void createSession_shouldInitializeWaitingSessionWithWelcomeMessage() {
        SupportSession session = service.createSession("S-001", "Nguyễn Văn A", "Đơn hàng");

        assertEquals("S-001", session.getSessionId());
        assertEquals("Nguyễn Văn A", session.getCustomerName());
        assertEquals(SessionStatus.WAITING, session.getStatus());
        assertEquals(1, session.getMessages().size());
        assertEquals(MessageType.JOIN, session.getMessages().get(0).getType());
    }

    @Test
    void assignAgent_shouldActivateSessionAndAddAssignMessage() {
        service.createSession("S-002", "Trần Thị B", "Lỗi kỹ thuật");

        SupportSession updated = service.assignAgent("S-002", "Minh Anh");

        assertEquals(SessionStatus.ACTIVE, updated.getStatus());
        assertEquals("Minh Anh", updated.getAgentName());
        assertEquals(2, updated.getMessages().size());
        assertEquals(MessageType.ASSIGN, updated.getMessages().get(1).getType());
    }

    @Test
    void closeSession_shouldMarkClosedAndRejectNewMessages() {
        service.createSession("S-003", "Lê Văn C", "Tư vấn");
        service.assignAgent("S-003", "Hùng");
        service.closeSession("S-003", "Hùng");

        SupportSession closed = service.getSession("S-003").orElseThrow();
        assertEquals(SessionStatus.CLOSED, closed.getStatus());
        assertNotNull(closed.getClosedAt());

        ChatMessage extra = new ChatMessage("S-003", "Lê Văn C", SenderRole.CUSTOMER, "Alo?", MessageType.CHAT);
        assertThrows(IllegalStateException.class, () -> service.addMessage("S-003", extra));
    }
}
