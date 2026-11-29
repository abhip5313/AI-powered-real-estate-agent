package com.realestate.backend.ai;

import com.realestate.backend.exception.AiServiceException;
import org.springframework.http.HttpStatus;

import java.util.Locale;

/**
 * Turns any error thrown while talking to Gemini into a friendly AiServiceException.
 * The technical details stay in the server log; the user only sees the safe message.
 */
public final class GeminiErrorTranslator {

    static final String MSG_RATE_LIMIT =
            "The AI assistant has reached its free usage limit for now. Please wait a minute and try again.";
    static final String MSG_CONFIGURATION =
            "The AI assistant is not available right now because of a configuration problem. Please try again later.";
    static final String MSG_UNAVAILABLE =
            "The AI service is temporarily unavailable or took too long to answer. Please try again in a moment.";
    static final String MSG_GENERIC =
            "The AI assistant could not process your request. Please try again.";

    private GeminiErrorTranslator() {
    }

    public static AiServiceException translate(Throwable error) {
        String details = describe(error);

        // 429: free tier limit (per minute or per day)
        if (containsAny(details, "429", "resource_exhausted", "quota", "rate limit")) {
            return new AiServiceException(HttpStatus.TOO_MANY_REQUESTS, MSG_RATE_LIMIT, error);
        }

        // Wrong or blocked key, or a model name that does not exist: a problem on our side
        if (containsAny(details, "api_key_invalid", "api key not valid", "permission_denied",
                "unauthenticated", "not_found", "is not found")) {
            return new AiServiceException(HttpStatus.SERVICE_UNAVAILABLE, MSG_CONFIGURATION, error);
        }

        // Google is down or slow, or there is no internet
        if (containsAny(details, "unavailable", "overloaded", "deadline_exceeded", "timeout",
                "timed out", "unknownhost", "connectexception", "connection refused", "503")) {
            return new AiServiceException(HttpStatus.SERVICE_UNAVAILABLE, MSG_UNAVAILABLE, error);
        }

        return new AiServiceException(HttpStatus.BAD_GATEWAY, MSG_GENERIC, error);
    }

    // Collects the class name and message of the error and of every "Caused by" below it
    private static String describe(Throwable error) {
        StringBuilder text = new StringBuilder();
        Throwable current = error;
        int depth = 0;
        while (current != null && depth < 10) {
            text.append(current.getClass().getSimpleName()).append(' ')
                    .append(current.getMessage()).append(' ');
            current = (current.getCause() == current) ? null : current.getCause();
            depth++;
        }
        return text.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}