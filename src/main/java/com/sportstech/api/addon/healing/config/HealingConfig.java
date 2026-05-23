package com.sportstech.api.addon.healing.config;

import java.io.InputStream;
import java.util.Properties;

/**
 * Configuration manager for the LLM-assisted self-healing add-on.
 * It is fully plug-and-play and loads from system properties or a default
 * properties file if present.
 */
public class HealingConfig {

    private static HealingConfig instance;
    private Properties properties;

    private boolean healingEnabled = false;
    private boolean persistenceEnabled = false;
    private double confidenceThreshold = 0.85;
    private int maxPayloadSize = 2048; // Trim payloads > 2KB before sending to LLM

    private HealingConfig() {
        properties = new Properties();
        loadProperties();

        // System properties override file properties
        healingEnabled = Boolean.parseBoolean(resolveProperty(
                "healing.enabled", "self.healing.enabled", "false"));
        persistenceEnabled = Boolean.parseBoolean(resolveProperty(
                "healing.persistence-enabled", "self.healing.auto.write.enabled", "false"));

        try {
            confidenceThreshold = Double.parseDouble(System.getProperty("healing.confidence-threshold",
                    properties.getProperty("healing.confidence-threshold", "0.85")));
        } catch (NumberFormatException e) {
            confidenceThreshold = 0.85;
        }

        try {
            maxPayloadSize = Integer.parseInt(System.getProperty("healing.max-payload-size",
                    properties.getProperty("healing.max-payload-size", "2048")));
        } catch (NumberFormatException e) {
            maxPayloadSize = 2048;
        }
    }

    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("healing.properties")) {
            if (input != null) {
                properties.load(input);
            }
        } catch (Exception ex) {
            // Ignore if file doesn't exist, we fallback to defaults
        }
    }

    public static synchronized HealingConfig getInstance() {
        if (instance == null) {
            instance = new HealingConfig();
        }
        return instance;
    }

    public boolean isHealingEnabled() {
        return healingEnabled;
    }

    public boolean isPersistenceEnabled() {
        return persistenceEnabled;
    }

    public double getConfidenceThreshold() {
        return confidenceThreshold;
    }

    public int getMaxPayloadSize() {
        return maxPayloadSize;
    }

    private String resolveProperty(String primaryKey, String aliasKey, String defaultValue) {
        String primary = System.getProperty(primaryKey);
        if (primary != null && !primary.isBlank()) {
            return primary;
        }
        String alias = System.getProperty(aliasKey);
        if (alias != null && !alias.isBlank()) {
            return alias;
        }
        String filePrimary = properties.getProperty(primaryKey);
        if (filePrimary != null && !filePrimary.isBlank()) {
            return filePrimary;
        }
        return properties.getProperty(aliasKey, defaultValue);
    }
}
