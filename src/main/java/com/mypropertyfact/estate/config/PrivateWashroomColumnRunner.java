package com.mypropertyfact.estate.config;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Adds {@code property_listings.private_washroom} on startup if it is missing.
 * Production does not run {@code ddl-auto=update}, so the column for
 * {@link com.mypropertyfact.estate.entities.PropertyListing#getPrivateWashroom()} is created here.
 * Safe to run on every start: it does nothing once the column exists.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class PrivateWashroomColumnRunner implements ApplicationRunner {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (columnExists()) {
            return;
        }
        try {
            entityManager.createNativeQuery(
                            "ALTER TABLE property_listings ADD COLUMN private_washroom TINYINT(1) NULL")
                    .executeUpdate();
            log.info("Added column property_listings.private_washroom");
        } catch (PersistenceException e) {
            // Another instance may have added it at the same moment.
            log.warn("Could not add property_listings.private_washroom: {}", e.getMessage());
        }
    }

    private boolean columnExists() {
        Number count = (Number) entityManager.createNativeQuery(
                        """
                        SELECT COUNT(*) FROM information_schema.COLUMNS
                        WHERE TABLE_SCHEMA = DATABASE()
                          AND TABLE_NAME = 'property_listings'
                          AND COLUMN_NAME = 'private_washroom'
                        """)
                .getSingleResult();
        return count != null && count.intValue() > 0;
    }
}
