package com.realestate.backend.importer;

import com.realestate.backend.entity.Property;
import com.realestate.backend.repository.PropertyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PropertyCsvImporter {

    private static final Logger log = LoggerFactory.getLogger(PropertyCsvImporter.class);

    private static final String CITY = "Pune";
    private static final int BATCH_SIZE = 500;
    private static final long RANDOM_SEED = 42L;

    // Cleaning limits (heuristics to remove obviously broken rows)
    private static final int MAX_BHK = 6;
    private static final double MAX_AREA_SQFT = 10_000;
    private static final double MIN_SQFT_PER_BEDROOM = 250;
    private static final double MIN_PRICE_PER_SQFT = 1_500;
    private static final double MAX_PRICE_PER_SQFT = 40_000;

    private static final Pattern LEADING_NUMBER = Pattern.compile("^\\s*(\\d+)");

    // Used for SYNTHETIC amenities (the CSV has no amenity data)
    private static final List<String> AMENITY_POOL = List.of(
            "Gym", "Swimming Pool", "Clubhouse", "Children's Play Area",
            "24x7 Security", "Power Backup", "Lift", "Garden",
            "Jogging Track", "CCTV Surveillance"
    );

    private final PropertyRepository propertyRepository;
    private final ResourceLoader resourceLoader;

    public PropertyCsvImporter(PropertyRepository propertyRepository,
                               ResourceLoader resourceLoader) {
        this.propertyRepository = propertyRepository;
        this.resourceLoader = resourceLoader;
    }

    /**
     * Imports the CSV file and returns the number of properties saved.
     *
     * @param csvLocation e.g. "classpath:data/Pune_House_Data.csv"
     * @param maxRows     stop after this many imported rows; 0 or less means import everything
     */
    @Transactional
    public int importFromCsv(String csvLocation, int maxRows) throws IOException {
        Resource resource = resourceLoader.getResource(csvLocation);
        if (!resource.exists()) {
            log.warn("CSV file not found at {}. Nothing was imported.", csvLocation);
            return 0;
        }

        Random random = new Random(RANDOM_SEED);
        Map<String, Integer> skipped = new LinkedHashMap<>();
        List<Property> batch = new ArrayList<>();
        int rowsRead = 0;
        int imported = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

            reader.readLine(); // skip the header line

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                rowsRead++;

                Property property = toProperty(line, imported + 1, random, skipped);
                if (property == null) {
                    continue;
                }

                batch.add(property);
                imported++;

                if (batch.size() >= BATCH_SIZE) {
                    propertyRepository.saveAll(batch);
                    batch.clear();
                }
                if (maxRows > 0 && imported >= maxRows) {
                    break;
                }
            }
        }

        if (!batch.isEmpty()) {
            propertyRepository.saveAll(batch);
        }

        int totalSkipped = skipped.values().stream().mapToInt(Integer::intValue).sum();
        log.info("CSV import finished: {} rows read, {} imported, {} skipped.",
                rowsRead, imported, totalSkipped);
        skipped.forEach((reason, count) -> log.info("  skipped {} row(s): {}", count, reason));

        return imported;
    }

    // Converts one CSV line into a Property, or returns null if the row must be skipped
    private Property toProperty(String line, int sequence, Random random,
                                Map<String, Integer> skipped) {

        String[] fields = line.split(",", -1);
        if (fields.length != 9) {
            skip(skipped, "unexpected number of columns");
            return null;
        }

        // CSV columns: area_type, availability, size, society, total_sqft, bath, balcony, price, site_location
        String areaType = fields[0].trim();
        String size = fields[2].trim();
        String sqftText = fields[4].trim();
        String bathText = fields[5].trim();
        String priceText = fields[7].trim();
        String location = fields[8].trim();

        if (location.isEmpty() || location.equalsIgnoreCase("other")) {
            skip(skipped, "missing or generic location");
            return null;
        }

        Integer bhk = parseLeadingInt(size);
        if (bhk == null) {
            skip(skipped, "missing size");
            return null;
        }
        if (bhk < 1 || bhk > MAX_BHK) {
            skip(skipped, "BHK outside 1-" + MAX_BHK);
            return null;
        }

        Integer bathrooms = parseInt(bathText);
        if (bathrooms == null) {
            skip(skipped, "missing bathrooms");
            return null;
        }
        if (bathrooms < 1 || bathrooms > bhk + 2) {
            skip(skipped, "implausible bathroom count");
            return null;
        }

        Double area = parseArea(sqftText);
        if (area == null) {
            skip(skipped, "unusable area value");
            return null;
        }
        if (area > MAX_AREA_SQFT || area / bhk < MIN_SQFT_PER_BEDROOM) {
            skip(skipped, "implausible area");
            return null;
        }

        Double priceLakhs = parseDouble(priceText);
        if (priceLakhs == null || priceLakhs <= 0) {
            skip(skipped, "missing or invalid price");
            return null;
        }

        double pricePerSqft = priceLakhs * 100_000 / area;
        if (pricePerSqft < MIN_PRICE_PER_SQFT || pricePerSqft > MAX_PRICE_PER_SQFT) {
            skip(skipped, "implausible price per sq ft");
            return null;
        }

        // ----- Real, mapped fields -----
        BigDecimal price = BigDecimal.valueOf(priceLakhs)
                .multiply(BigDecimal.valueOf(100_000))
                .setScale(2, RoundingMode.HALF_UP);
        double roundedArea = Math.round(area * 10.0) / 10.0;

        // Derived: the CSV only has "area_type"; a plot area means an independent house
        String propertyType = areaType.toLowerCase().contains("plot") ? "House" : "Apartment";
        String title = bhk + " BHK " + propertyType + " in " + location;

        // ----- SYNTHETIC demo fields (not in the CSV) -----
        boolean parking = random.nextInt(100) < (propertyType.equals("House") ? 85 : 65);

        List<String> shuffled = new ArrayList<>(AMENITY_POOL);
        Collections.shuffle(shuffled, random);
        int amenityCount = 2 + random.nextInt(4); // 2 to 5 amenities
        String amenities = String.join(", ", shuffled.subList(0, amenityCount));

        String imageUrl = "https://picsum.photos/seed/pune-" + sequence + "/800/600";

        String description = "Spacious " + bhk + " BHK " + propertyType.toLowerCase()
                + " in " + location + ", " + CITY + ", with " + Math.round(roundedArea)
                + " sq ft of area and " + bathrooms + " bathroom(s). "
                + "Amenities: " + amenities + ". "
                + (parking ? "Parking available." : "No dedicated parking.");

        return new Property(title, CITY, location, price, bhk, bhk, bathrooms,
                roundedArea, propertyType, parking, amenities, imageUrl, description);
    }

    // "2 BHK" -> 2, "4 Bedroom" -> 4, "1 RK" -> 1
    private Integer parseLeadingInt(String text) {
        Matcher matcher = LEADING_NUMBER.matcher(text);
        return matcher.find() ? Integer.valueOf(matcher.group(1)) : null;
    }

    private Integer parseInt(String text) {
        try {
            return Integer.valueOf(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Double parseDouble(String text) {
        try {
            return Double.valueOf(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // "1056" -> 1056.0, "2100 - 2850" -> 2475.0 (average), "34.46Sq. Meter" -> null
    private Double parseArea(String text) {
        try {
            if (text.contains("-")) {
                String[] parts = text.split("-");
                if (parts.length != 2) {
                    return null;
                }
                return (Double.parseDouble(parts[0].trim()) + Double.parseDouble(parts[1].trim())) / 2;
            }
            return Double.parseDouble(text.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private void skip(Map<String, Integer> skipped, String reason) {
        skipped.merge(reason, 1, Integer::sum);
    }
}