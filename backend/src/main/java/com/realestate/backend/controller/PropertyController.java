package com.realestate.backend.controller;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.service.PropertyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/properties")
public class PropertyController {

    private final PropertyService propertyService;

    public PropertyController(PropertyService propertyService) {
        this.propertyService = propertyService;
    }

    // GET /api/properties?page=0&size=10
    @GetMapping
    public ResponseEntity<PageResponse<PropertyResponse>> getAllProperties(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "Page cannot be negative") int page,
            @RequestParam(defaultValue = "10")
            @Min(value = 1, message = "Size must be at least 1")
            @Max(value = 50, message = "Size must be at most 50") int size) {

        return ResponseEntity.ok(propertyService.getAllProperties(page, size));
    }

    // GET /api/properties/5
    @GetMapping("/{id}")
    public ResponseEntity<PropertyResponse> getPropertyById(@PathVariable Long id) {
        return ResponseEntity.ok(propertyService.getPropertyById(id));
    }

    // POST /api/properties/search
    @PostMapping("/search")
    public ResponseEntity<PageResponse<PropertyResponse>> searchProperties(
            @Valid @RequestBody PropertySearchRequest request) {

        return ResponseEntity.ok(propertyService.searchProperties(request));
    }
}