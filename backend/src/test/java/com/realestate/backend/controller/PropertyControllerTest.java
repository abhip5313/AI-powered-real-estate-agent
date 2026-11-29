package com.realestate.backend.controller;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.entity.Property;
import com.realestate.backend.exception.InvalidSearchRequestException;
import com.realestate.backend.exception.ResourceNotFoundException;
import com.realestate.backend.service.PropertyService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PropertyController.class)
class PropertyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PropertyService propertyService;

    @Test
    void unknownPropertyId_returns404() throws Exception {
        when(propertyService.getPropertyById(99L))
                .thenThrow(new ResourceNotFoundException("Property not found with id: 99"));

        mockMvc.perform(get("/api/properties/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Property not found with id: 99"));
    }

    @Test
    void idThatIsNotANumber_returns400() throws Exception {
        mockMvc.perform(get("/api/properties/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid value 'abc' for parameter 'id'"));
    }

    @Test
    void pageSizeTooLarge_returns400() throws Exception {
        mockMvc.perform(get("/api/properties").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors[0]").value("Size must be at most 50"));
    }

    @Test
    void searchWithMinPriceAboveMaxPrice_returns400() throws Exception {
        when(propertyService.searchProperties(any()))
                .thenThrow(new InvalidSearchRequestException("Minimum price cannot be greater than maximum price"));

        mockMvc.perform(post("/api/properties/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"minPrice\": 9000000, \"maxPrice\": 5000000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Minimum price cannot be greater than maximum price"));
    }

    @Test
    void searchWithImpossibleBhk_returns400() throws Exception {
        mockMvc.perform(post("/api/properties/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bhk\": 50}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.validationErrors[0]").value("bhk: BHK must be between 1 and 20"));
    }

    @Test
    void validSearch_returnsPageAndPassesFiltersToService() throws Exception {
        PropertyResponse property = PropertyResponse.from(new Property(
                "2 BHK in Wakad", "Pune", "Wakad", BigDecimal.valueOf(6_500_000),
                2, 2, 2, 950.0, "Apartment", true, "Gym",
                "https://example.com/image.jpg", "Nice flat"));

        when(propertyService.searchProperties(any())).thenReturn(
                new PageResponse<>(List.of(property), 0, 10, 1, 1, true));

        mockMvc.perform(post("/api/properties/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"city": "Pune", "bhk": 2, "maxPrice": 7000000, "parking": true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("2 BHK in Wakad"));

        ArgumentCaptor<PropertySearchRequest> captor = ArgumentCaptor.forClass(PropertySearchRequest.class);
        verify(propertyService).searchProperties(captor.capture());
        PropertySearchRequest request = captor.getValue();
        assertEquals("Pune", request.getCity());
        assertEquals(2, request.getBhk());
        assertEquals(Boolean.TRUE, request.getParking());
        assertEquals(0, request.getMaxPrice().compareTo(BigDecimal.valueOf(7_000_000)));
    }
}