package com.realestate.backend.dto;

import com.realestate.backend.entity.Property;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class PropertyResponse {

    private Long id;
    private String title;
    private String city;
    private String location;
    private BigDecimal price;
    private Integer bhk;
    private Integer bedrooms;
    private Integer bathrooms;
    private Double area;
    private String propertyType;
    private Boolean parking;
    private List<String> amenities;
    private String imageUrl;
    private String description;

    public PropertyResponse() {
    }

    // Converts a database entity into a response object
    public static PropertyResponse from(Property property) {
        PropertyResponse response = new PropertyResponse();
        response.id = property.getId();
        response.title = property.getTitle();
        response.city = property.getCity();
        response.location = property.getLocation();
        response.price = property.getPrice();
        response.bhk = property.getBhk();
        response.bedrooms = property.getBedrooms();
        response.bathrooms = property.getBathrooms();
        response.area = property.getArea();
        response.propertyType = property.getPropertyType();
        response.parking = property.getParking();
        response.amenities = splitAmenities(property.getAmenities());
        response.imageUrl = property.getImageUrl();
        response.description = property.getDescription();
        return response;
    }

    // "Gym, Swimming Pool" -> ["Gym", "Swimming Pool"]
    private static List<String> splitAmenities(String amenities) {
        if (amenities == null || amenities.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(amenities.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCity() {
        return city;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getBhk() {
        return bhk;
    }

    public Integer getBedrooms() {
        return bedrooms;
    }

    public Integer getBathrooms() {
        return bathrooms;
    }

    public Double getArea() {
        return area;
    }

    public String getPropertyType() {
        return propertyType;
    }

    public Boolean getParking() {
        return parking;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public String getDescription() {
        return description;
    }
}