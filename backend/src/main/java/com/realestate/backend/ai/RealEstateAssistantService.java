package com.realestate.backend.ai;

import com.realestate.backend.dto.ChatRequest;
import com.realestate.backend.dto.ChatResponse;
import com.realestate.backend.service.PropertyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@SuppressWarnings("removal")
@Service
public class RealEstateAssistantService {

    private static final Logger log = LoggerFactory.getLogger(RealEstateAssistantService.class);

    private final ChatClient chatClient;
    private final PropertyService propertyService;
    private final ConversationContextStore contextStore;

    public RealEstateAssistantService(ChatClient chatClient,
                                      PropertyService propertyService,
                                      ConversationContextStore contextStore) {
        this.chatClient = chatClient;
        this.propertyService = propertyService;
        this.contextStore = contextStore;
    }

    public ChatResponse chat(ChatRequest request) {
        // No id sent = a brand new conversation
        String conversationId = isBlank(request.getConversationId())
                ? UUID.randomUUID().toString()
                : request.getConversationId().trim();

        // A new tool object per request, so found/compared properties belong to this request only
        PropertySearchTool tools = new PropertySearchTool(propertyService, contextStore, conversationId);

        String answer;
        try {
            answer = chatClient.prompt()
                    .user(request.getMessage().trim())
                    // The memory advisor uses this id to load and save this conversation's history
                    .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .tools(tools)
                    .call()
                    .content();
        } catch (RuntimeException ex) {
            // Full technical details go to the server log only
            log.error("Gemini request failed (conversationId={})", conversationId, ex);
            throw GeminiErrorTranslator.translate(ex);
        }

        if (isBlank(answer)) {
            answer = "Sorry, I could not come up with an answer. Please try rephrasing your question.";
        }

        // Cards and the comparison table come from the database (via the tools), never from the AI's text
        return new ChatResponse(answer, tools.getFoundProperties(), tools.getComparedProperties(), conversationId);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}