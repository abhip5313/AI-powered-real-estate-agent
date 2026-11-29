package com.realestate.backend.ai;

import com.realestate.backend.dto.PropertyResponse;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Remembers, per conversation, the properties shown in the most recent search.
 * This is what lets "compare #1 and #3" work: the numbers on the cards match this list.
 * Kept in server RAM, so it is cleared when the backend restarts.
 */
@Component
public class ConversationContextStore {

    private static final int MAX_CONVERSATIONS = 500;

    // Least recently used conversations are dropped first, so memory cannot grow forever
    private final Map<String, List<PropertyResponse>> lastResults = Collections.synchronizedMap(
            new LinkedHashMap<String, List<PropertyResponse>>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<PropertyResponse>> eldest) {
                    return size() > MAX_CONVERSATIONS;
                }
            });

    public void saveLastResults(String conversationId, List<PropertyResponse> properties) {
        lastResults.put(conversationId, List.copyOf(properties));
    }

    public List<PropertyResponse> getLastResults(String conversationId) {
        List<PropertyResponse> results = lastResults.get(conversationId);
        return results == null ? List.of() : results;
    }
}