package com.realestate.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChatRequest {

    @NotBlank(message = "Message must not be empty")
    @Size(max = 500, message = "Message must be at most 500 characters")
    private String message;

    // Optional: the same id means the same conversation (used for memory in Step 3.4)
    @Size(max = 100, message = "Conversation id must be at most 100 characters")
    private String conversationId;

    public ChatRequest() {
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getConversationId() {
        return conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }
}