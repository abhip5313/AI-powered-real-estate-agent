package com.realestate.backend.dto;

import java.util.List;

public class ChatResponse {

    private String response;

    // Search results, shown as property cards
    private List<PropertyResponse> properties;

    // Properties chosen for comparison, shown as a comparison table (empty if no comparison)
    private List<PropertyResponse> comparison;

    private String conversationId;

    public ChatResponse() {
    }

    public ChatResponse(String response, List<PropertyResponse> properties,
                        List<PropertyResponse> comparison, String conversationId) {
        this.response = response;
        this.properties = properties;
        this.comparison = comparison;
        this.conversationId = conversationId;
    }

    public String getResponse() {
        return response;
    }

    public List<PropertyResponse> getProperties() {
        return properties;
    }

    public List<PropertyResponse> getComparison() {
        return comparison;
    }

    public String getConversationId() {
        return conversationId;
    }
}