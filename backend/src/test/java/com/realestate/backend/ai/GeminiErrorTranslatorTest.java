package com.realestate.backend.ai;

import com.realestate.backend.exception.AiServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.net.SocketTimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class GeminiErrorTranslatorTest {

    @Test
    void freeLimitReached_becomes429() {
        Throwable error = new RuntimeException("Failed to generate content",
                new RuntimeException("429 RESOURCE_EXHAUSTED. You exceeded your current quota"));

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_RATE_LIMIT, result.getMessage());
    }

    @Test
    void invalidApiKey_becomesConfigurationProblem() {
        Throwable error = new RuntimeException("Failed to generate content",
                new RuntimeException("400 INVALID_ARGUMENT. API key not valid. reason: API_KEY_INVALID"));

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_CONFIGURATION, result.getMessage());
    }

    @Test
    void permissionDenied_becomesConfigurationProblem() {
        Throwable error = new RuntimeException("403 PERMISSION_DENIED. Permission denied on the service.");

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_CONFIGURATION, result.getMessage());
    }

    @Test
    void googleUnavailable_becomesTemporaryProblem() {
        Throwable error = new RuntimeException("503 UNAVAILABLE. The model is overloaded.");

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_UNAVAILABLE, result.getMessage());
    }

    @Test
    void networkTimeout_becomesTemporaryProblem() {
        Throwable error = new RuntimeException("Failed to generate content",
                new SocketTimeoutException("Read timed out"));

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_UNAVAILABLE, result.getMessage());
    }

    @Test
    void unknownError_becomes502_andNeverLeaksDetails() {
        Throwable error = new IllegalStateException("something strange with secret-detail-123");

        AiServiceException result = GeminiErrorTranslator.translate(error);

        assertEquals(HttpStatus.BAD_GATEWAY, result.getStatus());
        assertEquals(GeminiErrorTranslator.MSG_GENERIC, result.getMessage());
        assertFalse(result.getMessage().contains("secret-detail-123"));
    }
}