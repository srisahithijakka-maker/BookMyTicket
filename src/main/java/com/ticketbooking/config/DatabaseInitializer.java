package com.ticketbooking.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

/**
 * Database initializer that runs schema.sql and data.sql on startup.
 * We run these manually to handle the DELIMITER syntax for triggers.
 */
@Component
public class DatabaseInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DatabaseInitializer.class);
    private final JdbcTemplate jdbcTemplate;

    public DatabaseInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initDatabase() {
        try {
            logger.info("Initializing database schema...");
            executeSqlFile("schema.sql");
            logger.info("Schema created successfully.");

            logger.info("Loading seed data...");
            executeSqlFile("data.sql");
            logger.info("Seed data loaded successfully.");

        } catch (Exception e) {
            logger.error("Database initialization failed: {}", e.getMessage());
            throw new RuntimeException("Failed to initialize database", e);
        }
    }

    /**
     * Read and execute a SQL file, handling DELIMITER for trigger syntax.
     * Standard Spring SQL runners don't support DELIMITER, so we parse it manually.
     */
    private void executeSqlFile(String filename) throws Exception {
        ClassPathResource resource = new ClassPathResource(filename);
        String content;
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            content = reader.lines().collect(Collectors.joining("\n"));
        }

        // Handle DELIMITER blocks for trigger definitions
        // Split on DELIMITER $$ ... DELIMITER ;
        String[] delimiterParts = content.split("DELIMITER \\$\\$");

        for (int i = 0; i < delimiterParts.length; i++) {
            String part = delimiterParts[i];

            if (i == 0) {
                // Regular SQL before the first DELIMITER
                executeStatements(part, ";");
            } else {
                // Inside a DELIMITER $$ block
                String[] subParts = part.split("DELIMITER ;");

                if (subParts.length > 0) {
                    // The trigger body uses $$ as delimiter
                    String triggerBlock = subParts[0].trim();
                    if (triggerBlock.endsWith("$$")) {
                        triggerBlock = triggerBlock.substring(0, triggerBlock.length() - 2).trim();
                    }
                    if (!triggerBlock.isEmpty()) {
                        try {
                            jdbcTemplate.execute(triggerBlock);
                        } catch (Exception e) {
                            logger.warn("Trigger creation warning: {}", e.getMessage());
                        }
                    }
                }

                // SQL after DELIMITER ; (back to normal)
                if (subParts.length > 1) {
                    executeStatements(subParts[1], ";");
                }
            }
        }
    }

    /**
     * Split SQL text by delimiter and execute each statement.
     */
    private void executeStatements(String sql, String delimiter) {
        String[] statements = sql.split(delimiter);
        for (String stmt : statements) {
            // Strip out comment lines so statements preceded by comments are not discarded
            StringBuilder cleanSql = new StringBuilder();
            for (String line : stmt.split("\r?\n")) {
                String trimmedLine = line.trim();
                if (!trimmedLine.startsWith("--")) {
                    cleanSql.append(line).append("\n");
                }
            }
            String executable = cleanSql.toString().trim();
            if (!executable.isEmpty()) {
                try {
                    jdbcTemplate.execute(executable);
                } catch (Exception e) {
                    // Log but don't fail on individual statements (e.g., DROP IF EXISTS warnings)
                    logger.debug("Statement warning: {}", e.getMessage());
                }
            }
        }
    }
}
