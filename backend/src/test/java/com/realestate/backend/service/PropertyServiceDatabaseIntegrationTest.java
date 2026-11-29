package com.realestate.backend.service;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.exception.InvalidSearchRequestException;
import com.realestate.backend.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Talks to the real MySQL database (real_estate_db) that you already imported.
 * It only runs when the DB_PASSWORD environment variable is set, and MySQL must be running.
 */
@SpringBootTest(properties = "spring.ai.google.genai.api-key=dummy-key-never-used-in-this-test")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
class PropertyServiceDatabaseIntegrationTest {

    @Autowired
    private PropertyService propertyService;

    @Test
    void importedDataIsAvailable() {
        PageResponse<PropertyResponse> page = propertyService.getAllProperties(0, 5);

        assertTrue(page.getTotalElements() >= 20,
                "the database should contain at least the 20 required properties");
        assertEquals(5, page.getContent().size());
    }

    @Test
    void search_bhkAndMaxPrice_returnsOnlyMatchingPropertiesCheapestFirst() {
        PropertySearchRequest request = new PropertySearchRequest();
        request.setBhk(2);
        request.setMaxPrice(new BigDecimal("7000000"));
        request.setSize(20);

        PageResponse<PropertyResponse> result = propertyService.searchProperties(request);

        assertFalse(result.getContent().isEmpty(), "the dataset should contain 2 BHK homes under 70 lakh");

        BigDecimal previousPrice = BigDecimal.ZERO;
        for (PropertyResponse property : result.getContent()) {
            assertEquals(2, property.getBhk());
            assertTrue(property.getPrice().compareTo(new BigDecimal("7000000")) <= 0);
            assertTrue(property.getPrice().compareTo(previousPrice) >= 0, "results must be cheapest first");
            previousPrice = property.getPrice();
        }
    }

    @Test
    void search_parkingTrue_returnsOnlyPropertiesWithParking() {
        PropertySearchRequest request = new PropertySearchRequest();
        request.setParking(true);
        request.setSize(20);

        PageResponse<PropertyResponse> result = propertyService.searchProperties(request);

        assertFalse(result.getContent().isEmpty());
        result.getContent().forEach(property -> assertEquals(Boolean.TRUE, property.getParking()));
    }

    @Test
    void search_locationIsCaseInsensitive() {
        String location = propertyService.getAllProperties(0, 1).getContent().get(0).getLocation();

        PropertySearchRequest request = new PropertySearchRequest();
        request.setLocation(location.toUpperCase());
        request.setSize(20);

        PageResponse<PropertyResponse> result = propertyService.searchProperties(request);

        assertFalse(result.getContent().isEmpty());
        result.getContent().forEach(property ->
                assertTrue(property.getLocation().toLowerCase().contains(location.toLowerCase())));
    }

    @Test
    void getById_returnsTheSameProperty() {
        PropertyResponse first = propertyService.getAllProperties(0, 1).getContent().get(0);

        PropertyResponse loaded = propertyService.getPropertyById(first.getId());

        assertEquals(first.getTitle(), loaded.getTitle());
        assertEquals(0, first.getPrice().compareTo(loaded.getPrice()));
    }

    @Test
    void getById_unknownId_throwsNotFound() {
        assertThrows(ResourceNotFoundException.class,
                () -> propertyService.getPropertyById(Long.MAX_VALUE));
    }

    @Test
    void search_minPriceAboveMaxPrice_throwsInvalidSearch() {
        PropertySearchRequest request = new PropertySearchRequest();
        request.setMinPrice(new BigDecimal("9000000"));
        request.setMaxPrice(new BigDecimal("5000000"));

        assertThrows(InvalidSearchRequestException.class, () -> propertyService.searchProperties(request));
    }
}