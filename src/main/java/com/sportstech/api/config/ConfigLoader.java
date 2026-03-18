package com.sportstech.api.config;

import java.io.InputStream;
import java.util.Properties;

public class ConfigLoader {
    private final Properties properties;
    private static ConfigLoader configLoader;

    private ConfigLoader() {
        String env = System.getProperty("app.env");
        if (env == null || env.isEmpty()) {
            env = System.getProperty("env");
        }
        if (env == null || env.isEmpty()) {
            env = "dev";
        }

        properties = new Properties();
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("config/" + env + ".properties")) {
            if (is == null)
                throw new RuntimeException("Property file not found: config/" + env + ".properties");
            properties.load(is);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load property file for env: " + env, e);
        }
    }

    public static ConfigLoader getInstance() {
        if (configLoader == null)
            configLoader = new ConfigLoader();
        return configLoader;
    }

    public String getProperty(String key) {
        return properties.getProperty(key);
    }
}