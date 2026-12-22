package com.student.support.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SupportRestControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void sessionLifecycleViaRestEndpoints_shouldSucceed() throws Exception {
        mockMvc.perform(post("/api/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sessionId\":\"REST-100\",\"customerName\":\"Hoàng\",\"topic\":\"Thanh toán\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("REST-100"))
                .andExpect(jsonPath("$.status").value("WAITING"));

        mockMvc.perform(post("/api/sessions/REST-100/assign")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"agentName\":\"Linh CSKH\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.agentName").value("Linh CSKH"));

        mockMvc.perform(get("/api/sessions/REST-100/messages"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(post("/api/sessions/REST-100/close")
                        .param("closedBy", "Linh CSKH"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }
}
