package com.realestate.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public class PropertySearchRequest {

    @Size(max = 100, message = "City must be at most 100 characters")
    private String city;

    @Size(max = 100, message = "Location must be at most 100 characters")
    private String location;

    @DecimalMin(value = "0", message = "Minimum price cannot be negative")
    private BigDecimal minPrice;

    @DecimalMin(value = "0", message = "Maximum price cannot be negative")
    private BigDecimal maxPrice;

    @Min(value = 1, message = "BHK must be between 1 and 20")
    @Max(value = 20, message = "BHK must be between 1 and 20")
    private Integer bhk;

    @Min(value = 0, message = "Bedrooms must be between 0 and 20")
    @Max(value = 20, message = "Bedrooms must be between 0 and 20")
    private Integer bedrooms;

    @Min(value = 0, message = "Bathrooms must be between 0 and 20")
    @Max(value = 20, message = "Bathrooms must be between 0 and 20")
    private Integer bathrooms;

    private Boolean parking;

    @Size(max = 50, message = "Property type must be at most 50 characters")
    private String propertyType;

    @Size(max = 20, message = "At most 20 amenities can be selected")
    private List<@Size(max = 50, message = "Each amenity must be at most 50 characters") String> amenities;

    @Min(value = 0, message = "Page cannot be negative")
    private Integer page;

    @Min(value = 1, message = "Size must be between 1 and 50")
    @Max(value = 50, message = "Size must be between 1 and 50")
    private Integer size;

    public PropertySearchRequest() {
    }

    public String getCity() {
        return city;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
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

    public Boolean getParking() {
        return parking;
    }

    public String getPropertyType() {
        return propertyType;
    }

    public List<String> getAmenities() {
        return amenities;
    }

    public Integer getPage() {
        return page;
    }

    public Integer getSize() {
        return size;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public void setBhk(Integer bhk) {
        this.bhk = bhk;
    }

    public void setBedrooms(Integer bedrooms) {
        this.bedrooms = bedrooms;
    }

    public void setBathrooms(Integer bathrooms) {
        this.bathrooms = bathrooms;
    }

    public void setParking(Boolean parking) {
        this.parking = parking;
    }

    public void setPropertyType(String propertyType) {
        this.propertyType = propertyType;
    }

    public void setAmenities(List<String> amenities) {
        this.amenities = amenities;
    }

    public void setPage(Integer page) {
        this.page = page;
    }

    public void setSize(Integer size) {
        this.size = size;
    }
}