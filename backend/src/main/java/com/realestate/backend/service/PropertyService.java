package com.realestate.backend.service;

import com.realestate.backend.dto.PageResponse;
import com.realestate.backend.dto.PropertyResponse;
import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.entity.Property;
import com.realestate.backend.exception.InvalidSearchRequestException;
import com.realestate.backend.exception.ResourceNotFoundException;
import com.realestate.backend.repository.PropertyRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PropertyService {

    private final PropertyRepository propertyRepository;

    // Constructor injection: Spring supplies the repository automatically
    public PropertyService(PropertyRepository propertyRepository) {
        this.propertyRepository = propertyRepository;
    }

    // GET /api/properties
    public PageResponse<PropertyResponse> getAllProperties(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        Page<Property> result = propertyRepository.findAll(pageable);
        return toPageResponse(result);
    }

    // GET /api/properties/{id}
    public PropertyResponse getPropertyById(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Property not found with id: " + id));
        return PropertyResponse.from(property);
    }

    // POST /api/properties/search
    public PageResponse<PropertyResponse> searchProperties(PropertySearchRequest request) {
        validateSearchRequest(request);

        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 10;

        // Cheapest first, then by id so the order is always stable
        Pageable pageable = PageRequest.of(page, size,
                Sort.by("price").ascending().and(Sort.by("id").ascending()));

        Page<Property> result = propertyRepository.findAll(
                PropertySpecifications.fromRequest(request), pageable);
        return toPageResponse(result);
    }

    private void validateSearchRequest(PropertySearchRequest request) {
        if (request.getMinPrice() != null && request.getMaxPrice() != null
                && request.getMinPrice().compareTo(request.getMaxPrice()) > 0) {
            throw new InvalidSearchRequestException(
                    "Minimum price cannot be greater than maximum price");
        }
    }

    private PageResponse<PropertyResponse> toPageResponse(Page<Property> page) {
        List<PropertyResponse> content = page.getContent().stream()
                .map(PropertyResponse::from)
                .toList();
        return PageResponse.of(page, content);
    }
}