package com.realestate.backend.importer;

import com.realestate.backend.repository.PropertyRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class DataImportRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataImportRunner.class);

    private final PropertyRepository propertyRepository;
    private final PropertyCsvImporter importer;

    @Value("${app.import.enabled:true}")
    private boolean enabled;

    @Value("${app.import.csv-location:classpath:data/Pune_House_Data.csv}")
    private String csvLocation;

    @Value("${app.import.max-rows:0}")
    private int maxRows;

    public DataImportRunner(PropertyRepository propertyRepository, PropertyCsvImporter importer) {
        this.propertyRepository = propertyRepository;
        this.importer = importer;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!enabled) {
            log.info("CSV import is disabled (app.import.enabled=false).");
            return;
        }

        long existing = propertyRepository.count();
        if (existing > 0) {
            log.info("CSV import skipped: the properties table already has {} rows.", existing);
            return;
        }

        log.info("Properties table is empty. Importing from {} ...", csvLocation);
        importer.importFromCsv(csvLocation, maxRows);
    }
}