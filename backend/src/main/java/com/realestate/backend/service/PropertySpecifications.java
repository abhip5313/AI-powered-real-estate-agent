package com.realestate.backend.service;

import com.realestate.backend.dto.PropertySearchRequest;
import com.realestate.backend.entity.Property;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class PropertySpecifications {

    private PropertySpecifications() {
    }

    public static Specification<Property> fromRequest(PropertySearchRequest request) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(request.getCity())) {
                predicates.add(cb.equal(
                        cb.lower(root.get("city")),
                        request.getCity().trim().toLowerCase()));
            }

            if (hasText(request.getLocation())) {
                predicates.add(cb.like(
                        cb.lower(root.get("location")),
                        contains(request.getLocation()),
                        '\\'));
            }

            if (request.getMinPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), request.getMinPrice()));
            }

            if (request.getMaxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), request.getMaxPrice()));
            }

            if (request.getBhk() != null) {
                predicates.add(cb.equal(root.get("bhk"), request.getBhk()));
            }

            if (request.getBedrooms() != null) {
                predicates.add(cb.equal(root.get("bedrooms"), request.getBedrooms()));
            }

            if (request.getBathrooms() != null) {
                predicates.add(cb.equal(root.get("bathrooms"), request.getBathrooms()));
            }

            if (request.getParking() != null) {
                predicates.add(cb.equal(root.get("parking"), request.getParking()));
            }

            if (hasText(request.getPropertyType())) {
                predicates.add(cb.equal(
                        cb.lower(root.get("propertyType")),
                        request.getPropertyType().trim().toLowerCase()));
            }

            // Every requested amenity must be present in the amenities text
            if (request.getAmenities() != null) {
                for (String amenity : request.getAmenities()) {
                    if (hasText(amenity)) {
                        predicates.add(cb.like(
                                cb.lower(root.get("amenities")),
                                contains(amenity),
                                '\\'));
                    }
                }
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    // Builds a "%text%" pattern, escaping the LIKE wildcards % and _ typed by the user
    private static String contains(String value) {
        String escaped = value.trim().toLowerCase()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}