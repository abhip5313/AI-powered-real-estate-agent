package com.realestate.backend.ai;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.service.PropertyService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The tools Gemini can call. One new instance is created for every chat request,
 * so foundProperties and comparedProperties always belong to that request only.
 * It is NOT a Spring bean on purpose.
 */
public class PropertySearchTool {

    private static final Logger log = LoggerFactory.getLogger(PropertySearchTool.class);

    // Show at most this many properties to the AI and to the user
    private static final int MAX_RESULTS = 5;

    private final PropertyService propertyService;
    private final ConversationContextStore contextStore;
    private final String conversationId;

    // Real database records from the most recent search (returned to the frontend as cards)
    private volatile List<PropertyResponse> foundProperties = List.of();

    // Real database records chosen for comparison (returned to the frontend as a table)
    private volatile List<PropertyResponse> comparedProperties = List.of();

    public PropertySearchTool(PropertyService propertyService,
                              ConversationContextStore contextStore,
                              String conversationId) {
        this.propertyService = propertyService;
        this.contextStore = contextStore;
        this.conversationId = conversationId;
    }

    public List<PropertyResponse> getFoundProperties() {
        return foundProperties;
    }

    public List<PropertyResponse> getComparedProperties() {
        return comparedProperties;
    }

    // ------------------------------------------------------------------ search

    @Tool(description = "Search the real estate MySQL database for properties. "
            + "Use it whenever the user wants to find, show, filter or recommend properties. "
            + "Pass only the filters the user actually mentioned. Results are sorted cheapest first.")
    public SearchResult searchProperties(
            @ToolParam(description = "City name, for example Pune", required = false) String city,
            @ToolParam(description = "Area or locality, for example Hinjewadi or Wakad", required = false) String location,
            @ToolParam(description = "Minimum price in Indian rupees. 50 lakh = 5000000", required = false) Long minPrice,
            @ToolParam(description = "Maximum price in Indian rupees. 70 lakh = 7000000, 1 crore = 10000000", required = false) Long maxPrice,
            @ToolParam(description = "Number of BHK, for example 2 for a 2 BHK", required = false) Integer bhk,
            @ToolParam(description = "Number of bathrooms", required = false) Integer bathrooms,
            @ToolParam(description = "Set true only if the user wants a property with parking", required = false) Boolean parking,
            @ToolParam(description = "Property type, for example Apartment, Villa or House", required = false) String propertyType,
            @ToolParam(description = "Required amenities, for example Gym, Swimming Pool, Clubhouse", required = false) List<String> amenities) {

        log.info("AI tool call -> searchProperties(city={}, location={}, minPrice={}, maxPrice={}, bhk={}, "
                        + "bathrooms={}, parking={}, propertyType={}, amenities={})",
                city, location, minPrice, maxPrice, bhk, bathrooms, parking, propertyType, amenities);

        PropertySearchRequest request = new PropertySearchRequest();
        request.setCity(clean(city));
        request.setLocation(clean(location));
        request.setMinPrice(minPrice == null ? null : BigDecimal.valueOf(minPrice));
        request.setMaxPrice(maxPrice == null ? null : BigDecimal.valueOf(maxPrice));
        request.setBhk(bhk);
        request.setBathrooms(bathrooms);
        // parking=false would mean "no filter", so we only ever filter when it is true
        request.setParking(Boolean.TRUE.equals(parking) ? Boolean.TRUE : null);
        request.setPropertyType(clean(propertyType));
        request.setAmenities(amenities);
        request.setPage(0);
        request.setSize(MAX_RESULTS);

        PageResponse<PropertyResponse> page = propertyService.searchProperties(request);
        List<PropertyResponse> content = page.getContent();

        this.foundProperties = List.copyOf(content);

        // Remember these results so "compare #1 and #3" works later in the conversation.
        // An empty search does not replace them, because the earlier cards are still on the user's screen.
        if (!content.isEmpty()) {
            contextStore.saveLastResults(conversationId, content);
        }

        List<PropertySummary> summaries = new ArrayList<>();
        for (int i = 0; i < content.size(); i++) {
            summaries.add(PropertySummary.from(i + 1, content.get(i)));
        }

        String note;
        if (page.getTotalElements() == 0) {
            note = "No properties matched these filters.";
        } else if (page.getTotalElements() > summaries.size()) {
            note = "Showing only the cheapest " + summaries.size() + " of "
                    + page.getTotalElements() + " matching properties.";
        } else {
            note = "All matching properties are shown.";
        }

        log.info("AI tool result -> {} total matches, {} returned", page.getTotalElements(), summaries.size());
        return new SearchResult(page.getTotalElements(), summaries.size(), summaries, note);
    }

    // ----------------------------------------------------------------- compare

    @Tool(description = "Compare 2 or 3 of the properties that were shown to the user in their most recent "
            + "search of this conversation. Use it when the user asks to compare properties or asks which "
            + "one is better. Pass the position numbers shown on the property cards (#1, #2, #3...).")
    public ComparisonResult compareProperties(
            @ToolParam(description = "Position numbers of the properties to compare, 2 or 3 numbers, "
                    + "for example [1, 3]") List<Integer> positions) {

        log.info("AI tool call -> compareProperties(positions={})", positions);

        List<PropertyResponse> lastShown = contextStore.getLastResults(conversationId);
        if (lastShown.isEmpty()) {
            return ComparisonResult.failure("There are no earlier search results in this conversation. "
                    + "Ask the user to search for properties first.");
        }

        List<Integer> chosen = positions == null
                ? List.of()
                : positions.stream().filter(Objects::nonNull).distinct().toList();

        if (chosen.size() < 2 || chosen.size() > 3) {
            return ComparisonResult.failure("Exactly 2 or 3 different properties are needed. "
                    + "The user's last search showed " + lastShown.size() + " properties (#1 to #"
                    + lastShown.size() + ").");
        }

        for (Integer position : chosen) {
            if (position < 1 || position > lastShown.size()) {
                return ComparisonResult.failure("Position #" + position + " does not exist. "
                        + "The user's last search showed " + lastShown.size() + " properties (#1 to #"
                        + lastShown.size() + ").");
            }
        }

        List<PropertyResponse> selected = chosen.stream()
                .map(position -> lastShown.get(position - 1))
                .toList();
        this.comparedProperties = selected;

        List<ComparedProperty> compared = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) {
            PropertyResponse property = selected.get(i);
            compared.add(new ComparedProperty(
                    PropertySummary.from(chosen.get(i), property),
                    pricePerSqFt(property)));
        }

        log.info("AI tool result -> comparing {} properties", compared.size());
        return new ComparisonResult(true, "Comparison ready. The website shows a comparison table.", compared);
    }

    // ----------------------------------------------------------------- helpers

    private static String clean(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // Calculated here in Java, so the AI never has to do arithmetic
    private static Long pricePerSqFt(PropertyResponse property) {
        if (property.getPrice() == null || property.getArea() == null || property.getArea() <= 0) {
            return null;
        }
        return property.getPrice()
                .divide(BigDecimal.valueOf(property.getArea()), 0, RoundingMode.HALF_UP)
                .longValue();
    }

    // "₹65 Lakh", "₹1.25 Cr"
    private static String formatPrice(BigDecimal price) {
        if (price == null) {
            return "Price on request";
        }
        BigDecimal crore = BigDecimal.valueOf(10_000_000);
        BigDecimal lakh = BigDecimal.valueOf(100_000);
        if (price.compareTo(crore) >= 0) {
            return "₹" + trim(price.divide(crore, 2, RoundingMode.HALF_UP)) + " Cr";
        }
        if (price.compareTo(lakh) >= 0) {
            return "₹" + trim(price.divide(lakh, 2, RoundingMode.HALF_UP)) + " Lakh";
        }
        return "₹" + price.toPlainString();
    }

    private static String trim(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    // ---- What Gemini sees. Compact on purpose: no long descriptions, no image URLs ----

    public record SearchResult(long totalMatches,
                               int shownCount,
                               List<PropertySummary> properties,
                               String note) {
    }

    public record ComparisonResult(boolean success,
                                   String note,
                                   List<ComparedProperty> properties) {

        static ComparisonResult failure(String message) {
            return new ComparisonResult(false, message, List.of());
        }
    }

    public record ComparedProperty(PropertySummary details, Long pricePerSqFtInr) {
    }

    // position = the number shown on the property card (#1, #2, ...)
    public record PropertySummary(Integer position,
                                  Long id,
                                  String title,
                                  String city,
                                  String location,
                                  BigDecimal priceInr,
                                  String priceDisplay,
                                  Integer bhk,
                                  Integer bathrooms,
                                  Double areaSqFt,
                                  String propertyType,
                                  Boolean parking,
                                  List<String> amenities) {

        static PropertySummary from(int position, PropertyResponse p) {
            return new PropertySummary(
                    position,
                    p.getId(),
                    p.getTitle(),
                    p.getCity(),
                    p.getLocation(),
                    p.getPrice(),
                    formatPrice(p.getPrice()),
                    p.getBhk(),
                    p.getBathrooms(),
                    p.getArea(),
                    p.getPropertyType(),
                    p.getParking(),
                    p.getAmenities());
        }
    }
}