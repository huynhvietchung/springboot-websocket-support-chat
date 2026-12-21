package com.student.support.service;

import com.student.support.dto.SessionSummaryDto;
import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import com.student.support.model.SessionStatus;
import com.student.support.model.SupportSession;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages active and historical customer support chat sessions in memory.
 */
@Service
public class SupportChatService {

    public record ParticipantSession(String supportSessionId, String participantName, SenderRole role) {
    }

    private final Map<String, SupportSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, ParticipantSession> wsParticipants = new ConcurrentHashMap<>();

    public SupportSession createSession(String requestedSessionId, String customerName, String topic) {
        String sessionId = (requestedSessionId != null && !requestedSessionId.isBlank())
                ? requestedSessionId.trim()
                : UUID.randomUUID().toString().substring(0, 8);

        String cleanName = (customerName != null && !customerName.isBlank())
                ? customerName.trim()
                : "Khách hàng";
        String cleanTopic = (topic != null && !topic.isBlank())
                ? topic.trim()
                : "Hỗ trợ chung";

        SupportSession session = new SupportSession(sessionId, cleanName, cleanTopic);
        ChatMessage welcome = new ChatMessage(
                sessionId,
                "Hệ thống",
                SenderRole.SYSTEM,
                "Xin chào " + cleanName + ", yêu cầu \"" + cleanTopic + "\" đã được tiếp nhận. Vui lòng chờ nhân viên hỗ trợ kết nối...",
                MessageType.JOIN
        );
        session.addMessage(welcome);
        sessions.put(sessionId, session);
        return session;
    }

    public SupportSession assignAgent(String sessionId, String agentName) {
        SupportSession session = getRequiredSession(sessionId);
        if (session.getStatus() == SessionStatus.CLOSED) {
            throw new IllegalStateException("Không thể nhận phiên hỗ trợ đã đóng: " + sessionId);
        }

        String cleanAgent = (agentName != null && !agentName.isBlank()) ? agentName.trim() : "Nhân viên CSKH";
        session.setAgentName(cleanAgent);
        session.setStatus(SessionStatus.ACTIVE);

        ChatMessage assignMsg = new ChatMessage(
                sessionId,
                "Hệ thống",
                SenderRole.SYSTEM,
                cleanAgent + " đã tham gia phiên hỗ trợ.",
                MessageType.ASSIGN
        );
        session.addMessage(assignMsg);
        return session;
    }

    public ChatMessage addMessage(String sessionId, ChatMessage message) {
        SupportSession session = getRequiredSession(sessionId);
        if (session.getStatus() == SessionStatus.CLOSED) {
            throw new IllegalStateException("Phiên hỗ trợ đã kết thúc, không thể gửi thêm tin nhắn.");
        }
        message.setSessionId(sessionId);
        if (message.getTimestamp() == null) {
            message.setTimestamp(Instant.now());
        }
        if (message.getType() == null) {
            message.setType(MessageType.CHAT);
        }
        session.addMessage(message);
        return message;
    }

    public SupportSession closeSession(String sessionId, String closedBy) {
        SupportSession session = getRequiredSession(sessionId);
        if (session.getStatus() != SessionStatus.CLOSED) {
            session.setStatus(SessionStatus.CLOSED);
            session.setClosedAt(Instant.now());
            String actor = (closedBy != null && !closedBy.isBlank()) ? closedBy : "Hệ thống";
            ChatMessage closeMsg = new ChatMessage(
                    sessionId,
                    "Hệ thống",
                    SenderRole.SYSTEM,
                    "Phiên hỗ trợ đã được đóng bởi " + actor + ".",
                    MessageType.CLOSE
            );
            session.addMessage(closeMsg);
        }
        return session;
    }

    public Optional<SupportSession> getSession(String sessionId) {
        return Optional.ofNullable(sessions.get(sessionId));
    }

    public List<ChatMessage> getMessages(String sessionId) {
        return getSession(sessionId)
                .map(SupportSession::getMessages)
                .orElse(List.of());
    }

    public List<SessionSummaryDto> getAllSessions() {
        return sessions.values().stream()
                .sorted(Comparator.comparing(SupportSession::getCreatedAt).reversed())
                .map(this::toSummary)
                .toList();
    }

    public SessionSummaryDto toSummary(SupportSession session) {
        SessionSummaryDto dto = new SessionSummaryDto();
        dto.setSessionId(session.getSessionId());
        dto.setCustomerName(session.getCustomerName());
        dto.setTopic(session.getTopic());
        dto.setAgentName(session.getAgentName());
        dto.setStatus(session.getStatus());
        dto.setCreatedAt(session.getCreatedAt());
        dto.setClosedAt(session.getClosedAt());
        List<ChatMessage> msgs = session.getMessages();
        dto.setMessageCount(msgs.size());
        dto.setLastMessage(msgs.isEmpty() ? "" : msgs.get(msgs.size() - 1).getContent());
        return dto;
    }

    public void registerParticipant(String wsSessionId, String supportSessionId, String participantName, SenderRole role) {
        if (wsSessionId != null && supportSessionId != null) {
            wsParticipants.put(wsSessionId, new ParticipantSession(supportSessionId, participantName, role));
        }
    }

    public Optional<ParticipantSession> unregisterParticipant(String wsSessionId) {
        if (wsSessionId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(wsParticipants.remove(wsSessionId));
    }

    private SupportSession getRequiredSession(String sessionId) {
        SupportSession session = sessions.get(sessionId);
        if (session == null) {
            throw new IllegalArgumentException("Không tìm thấy phiên hỗ trợ: " + sessionId);
        }
        return session;
    }
}
