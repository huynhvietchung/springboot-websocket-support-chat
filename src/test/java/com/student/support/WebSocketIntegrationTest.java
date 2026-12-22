package com.student.support;

import com.student.support.dto.StartSessionRequest;
import com.student.support.model.ChatMessage;
import com.student.support.model.MessageType;
import com.student.support.model.SenderRole;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class WebSocketIntegrationTest {

    @LocalServerPort
    private int port;

    @Test
    void customerShouldStartSessionAndExchangeMessagesOverStompWebSocket() throws Exception {
        WebSocketStompClient stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new JacksonJsonMessageConverter());

        BlockingQueue<ChatMessage> receivedMessages = new LinkedBlockingDeque<>();
        String wsUrl = "ws://localhost:" + port + "/ws-support-raw";

        StompSession session = stompClient
                .connectAsync(wsUrl, new StompSessionHandlerAdapter() {})
                .get(5, TimeUnit.SECONDS);

        String supportSessionId = "WS-TEST-1";
        session.subscribe("/topic/session." + supportSessionId, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessage.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                receivedMessages.offer((ChatMessage) payload);
            }
        });

        // Wait briefly for subscription to register on simple broker
        Thread.sleep(200);

        session.send("/app/chat.start", new StartSessionRequest(supportSessionId, "Tuấn", "Kiểm thử WebSocket"));
        ChatMessage welcome = receivedMessages.poll(5, TimeUnit.SECONDS);
        assertNotNull(welcome, "Expected welcome message after /app/chat.start");
        assertEquals(MessageType.JOIN, welcome.getType());

        ChatMessage chatMsg = new ChatMessage(supportSessionId, "Tuấn", SenderRole.CUSTOMER, "Xin chào shop!", MessageType.CHAT);
        session.send("/app/chat.send/" + supportSessionId, chatMsg);

        ChatMessage echoed = receivedMessages.poll(5, TimeUnit.SECONDS);
        assertNotNull(echoed, "Expected chat message broadcast");
        assertEquals("Xin chào shop!", echoed.getContent());
        assertEquals(SenderRole.CUSTOMER, echoed.getSenderRole());

        session.disconnect();
    }
}
