package com.student.support.service;

import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SupportBotServiceTest {

    private final SupportBotService botService = new SupportBotService();

    @Test
    void generateReply_shouldReturnWarrantyInfoForWarrantyKeyword() {
        Optional<ChatMessage> reply = botService.generateReply("TZ-01", "Chính sách bảo hành thế nào?");

        assertTrue(reply.isPresent());
        assertEquals("TechZone Bot", reply.get().getSenderName());
        assertEquals(SenderRole.AGENT, reply.get().getSenderRole());
        assertEquals(MessageType.CHAT, reply.get().getType());
        assertTrue(reply.get().getContent().contains("bảo hành"));
    }

    @Test
    void generateReply_shouldReturnShippingInfoForShippingKeyword() {
        Optional<ChatMessage> reply = botService.generateReply("TZ-02", "Phí giao hàng bao nhiêu?");

        assertTrue(reply.isPresent());
        assertTrue(reply.get().getContent().contains("miễn phí giao hàng"));
    }

    @Test
    void generateReply_shouldReturnEmptyForBlankInput() {
        assertTrue(botService.generateReply("TZ-03", "   ").isEmpty());
    }
}
