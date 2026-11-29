package com.realestate.backend.ai;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.entity.Property;
import com.realestate.backend.service.PropertyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PropertySearchToolTest {

    private static final String CONVERSATION = "test-conversation";

    private PropertyService propertyService;
    private ConversationContextStore contextStore;
    private PropertySearchTool tool;

    @BeforeEach
    void setUp() {
        propertyService = mock(PropertyService.class);
        contextStore = new ConversationContextStore();
        tool = new PropertySearchTool(propertyService, contextStore, CONVERSATION);
    }

    // ------------------------------------------------------------------ helpers

    private static PropertyResponse property(String title, long price, double area) {
        Property entity = new Property(title, "Pune", "Wakad", BigDecimal.valueOf(price),
                2, 2, 2, area, "Apartment", true, "Gym, Swimming Pool",
                "https://example.com/image.jpg", "Test description");
        return PropertyResponse.from(entity);
    }

    private static PageResponse<PropertyResponse> page(List<PropertyResponse> content) {
        return new PageResponse<>(content, 0, 5, content.size(), 1, true);
    }

    private void givenSearchReturns(List<PropertyResponse> content) {
        when(propertyService.searchProperties(any(PropertySearchRequest.class))).thenReturn(page(content));
    }

    private PropertySearchTool.SearchResult searchAnything() {
        return tool.searchProperties(null, null, null, null, null, null, null, null, null);
    }

    private void givenThreePropertiesWereShown() {
        givenSearchReturns(List.of(
                property("A", 6_000_000, 1000),
                property("B", 5_000_000, 1250),
                property("C", 8_000_000, 1600)));
        searchAnything();
    }

    // ------------------------------------------------------------------- search

    @Test
    void search_passesCleanedFiltersToService() {
        givenSearchReturns(List.of());

        tool.searchProperties("Pune", "   ", null, 7_000_000L, 2, null, false, "", List.of("Gym"));

        ArgumentCaptor<PropertySearchRequest> captor = ArgumentCaptor.forClass(PropertySearchRequest.class);
        verify(propertyService).searchProperties(captor.capture());
        PropertySearchRequest request = captor.getValue();

        assertEquals("Pune", request.getCity());
        assertNull(request.getLocation(), "blank text must become null");
        assertEquals(0, request.getMaxPrice().compareTo(new BigDecimal("7000000")));
        assertEquals(2, request.getBhk());
        assertNull(request.getParking(), "parking=false must not filter");
        assertNull(request.getPropertyType(), "blank text must become null");
        assertEquals(List.of("Gym"), request.getAmenities());
        assertEquals(0, request.getPage());
        assertEquals(5, request.getSize());
    }

    @Test
    void search_parkingTrue_setsParkingFilter() {
        givenSearchReturns(List.of());

        tool.searchProperties(null, null, null, null, null, null, true, null, null);

        ArgumentCaptor<PropertySearchRequest> captor = ArgumentCaptor.forClass(PropertySearchRequest.class);
        verify(propertyService).searchProperties(captor.capture());
        assertEquals(Boolean.TRUE, captor.getValue().getParking());
    }

    @Test
    void search_numbersResultsAndRemembersThem() {
        givenSearchReturns(List.of(
                property("A", 5_000_000, 1000),
                property("B", 6_000_000, 1100),
                property("C", 7_000_000, 1200)));

        PropertySearchTool.SearchResult result = searchAnything();

        assertEquals(3, result.shownCount());
        assertEquals(1, result.properties().get(0).position());
        assertEquals(3, result.properties().get(2).position());
        assertEquals("₹50 Lakh", result.properties().get(0).priceDisplay());
        assertEquals(3, tool.getFoundProperties().size());
        assertEquals(3, contextStore.getLastResults(CONVERSATION).size());
    }

    @Test
    void search_emptyResult_keepsEarlierResults() {
        givenThreePropertiesWereShown();

        givenSearchReturns(List.of());
        PropertySearchTool secondRequestTool =
                new PropertySearchTool(propertyService, contextStore, CONVERSATION);
        secondRequestTool.searchProperties("Mumbai", null, null, null, null, null, null, null, null);

        assertTrue(secondRequestTool.getFoundProperties().isEmpty());
        assertEquals(3, contextStore.getLastResults(CONVERSATION).size(),
                "the cards from the earlier search are still on screen, so they stay comparable");
    }

    // ------------------------------------------------------------------ compare

    @Test
    void compare_withoutEarlierSearch_fails() {
        PropertySearchTool.ComparisonResult result = tool.compareProperties(List.of(1, 2));

        assertFalse(result.success());
        assertTrue(result.note().contains("no earlier search results"));
        assertTrue(tool.getComparedProperties().isEmpty());
    }

    @Test
    void compare_validPositions_returnsTheChosenProperties() {
        givenThreePropertiesWereShown();

        PropertySearchTool.ComparisonResult result = tool.compareProperties(List.of(1, 3));

        assertTrue(result.success());
        assertEquals(2, result.properties().size());

        PropertySearchTool.ComparedProperty first = result.properties().get(0);
        assertEquals("A", first.details().title());
        assertEquals(1, first.details().position());
        assertEquals(6000L, first.pricePerSqFtInr());

        PropertySearchTool.ComparedProperty second = result.properties().get(1);
        assertEquals("C", second.details().title());
        assertEquals(3, second.details().position());
        assertEquals(5000L, second.pricePerSqFtInr());

        assertEquals(2, tool.getComparedProperties().size());
    }

    @Test
    void compare_positionOutOfRange_fails() {
        givenThreePropertiesWereShown();

        PropertySearchTool.ComparisonResult result = tool.compareProperties(List.of(1, 9));

        assertFalse(result.success());
        assertTrue(result.note().contains("#9"));
        assertTrue(tool.getComparedProperties().isEmpty());
    }

    @Test
    void compare_onlyOneProperty_fails() {
        givenThreePropertiesWereShown();

        assertFalse(tool.compareProperties(List.of(2)).success());
    }

    @Test
    void compare_fourProperties_fails() {
        givenSearchReturns(List.of(
                property("A", 5_000_000, 1000),
                property("B", 6_000_000, 1000),
                property("C", 7_000_000, 1000),
                property("D", 8_000_000, 1000)));
        searchAnything();

        assertFalse(tool.compareProperties(List.of(1, 2, 3, 4)).success());
    }

    @Test
    void compare_samePositionTwice_fails() {
        givenThreePropertiesWereShown();

        assertFalse(tool.compareProperties(List.of(1, 1)).success());
    }

    @Test
    void compare_nullPositions_fails() {
        givenThreePropertiesWereShown();

        assertFalse(tool.compareProperties(null).success());
    }
}