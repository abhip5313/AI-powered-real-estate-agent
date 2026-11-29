package com.realestate.backend.controller;

import com.realestate.backend.ai.RealEstateAssistantService;
import com.realestate.backend.dto.ChatResponse;
import com.realestate.backend.exception.AiServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RealEstateAssistantService assistantService;

    @Test
    void validMessage_returnsAssistantResponse() throws Exception {
        when(assistantService.chat(any())).thenReturn(
                new ChatResponse("I found 1 matching property", List.of(), List.of(), "demo-session-1"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"message": "Find a 2 BHK in Pune under 70 lakhs", "conversationId": "demo-session-1"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.response").value("I found 1 matching property"))
                .andExpect(jsonPath("$.conversationId").value("demo-session-1"))
                .andExpect(jsonPath("$.properties").isArray())
                .andExpect(jsonPath("$.comparison").isArray());
    }

    @Test
    void blankMessage_returns400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors[0]").value("message: Message must not be empty"));
    }

    @Test
    void tooLongMessage_returns400() throws Exception {
        String longMessage = "a".repeat(501);

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"" + longMessage + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors[0]")
                        .value("message: Message must be at most 500 characters"));
    }

    @Test
    void malformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{this is not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request or invalid field type"));
    }

    @Test
    void aiRateLimit_returns429WithFriendlyMessage() throws Exception {
        when(assistantService.chat(any())).thenThrow(new AiServiceException(
                HttpStatus.TOO_MANY_REQUESTS, "Please wait a minute and try again.", new RuntimeException("raw")));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Find a 2 BHK\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").value("Please wait a minute and try again."));
    }

    @Test
    void unexpectedError_returns500WithoutLeakingDetails() throws Exception {
        when(assistantService.chat(any())).thenThrow(new IllegalStateException("secret-db-password-123"));

        String body = mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\": \"Find a 2 BHK\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected error occurred. Please try again later."))
                .andReturn().getResponse().getContentAsString();

        assertFalse(body.contains("secret-db-password-123"), "internal details must never reach the client");
    }
}