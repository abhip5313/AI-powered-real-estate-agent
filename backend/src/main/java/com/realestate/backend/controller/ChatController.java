package com.realestate.backend.controller;

import com.realestate.backend.ai.RealEstateAssistantService;
import com.realestate.backend.dto.ChatRequest;
import com.realestate.backend.dto.ChatResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final RealEstateAssistantService assistantService;

    public ChatController(RealEstateAssistantService assistantService) {
        this.assistantService = assistantService;
    }

    // POST /api/chat
    @PostMapping
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return assistantService.chat(request);
    }
}