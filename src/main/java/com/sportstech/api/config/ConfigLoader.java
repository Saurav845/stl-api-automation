package com.sportstech.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConfigLoader {

    private static final Logger log = LoggerFactory.getLogger(ConfigLoader.class);

    private final Properties properties = new Properties();
    private static ConfigLoader instance;

    private final String env;

    private ConfigLoader() {

        String envValue = System.getProperty("app.env");
        if (envValue == null || envValue.isEmpty()) {
            envValue = System.getProperty("env");
        }
        if (envValue == null || envValue.isEmpty()) {
            envValue = "dev";
        }

        this.env = envValue.trim().toLowerCase();

        loadProperties();
    }

    public static synchronized ConfigLoader getInstance() {
        if (instance == null) {
            instance = new ConfigLoader();
        }
        return instance;
    }

    private void loadProperties() {
        try {
            loadFile("config/default.properties");
            loadFile("config/" + env + ".properties");
            log.info("Config loaded — environment: {}", env);
        } catch (Exception e) {
            throw new RuntimeException("Failed to load config for env: " + env, e);
        }
    }

    private void loadFile(String path) {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(path)) {
            if (is != null) {
                properties.load(is);
                log.debug("Loaded config file: {}", path);
            } else {
                log.debug("Config file not found (skipped): {}", path);
            }
        } catch (Exception e) {
            throw new RuntimeException("Error loading config file: " + path, e);
        }
    }

    public String getProperty(String key) {
        String value = properties.getProperty(key);

        if (value == null || value.trim().isEmpty()) {
            throw new RuntimeException("Missing required config key: " + key);
        }

        return resolveEnvVars(value.trim());
    }

    public String getProperty(String key, String defaultValue) {
        String value = properties.getProperty(key);
        String resolved = (value == null || value.trim().isEmpty()) ? defaultValue : value.trim();
        return resolveEnvVars(resolved);
    }

    /**
     * Expands {@code ${VAR_NAME}} placeholders in a property value using
     * {@link System#getenv}.  Unset variables are replaced with an empty string
     * and a warning is emitted so missing secrets are surfaced early.
     */
    private String resolveEnvVars(String value) {
        if (value == null || !value.contains("${")) {
            return value;
        }
        Matcher m = Pattern.compile("\\$\\{([^}]+)\\}").matcher(value);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String varName = m.group(1);
            String envVal  = System.getenv(varName);
            if (envVal == null) {
                throw new RuntimeException(
                    "Required environment variable '" + varName + "' is not set. " +
                    "Load the correct env file before running tests: " +
                    "source env/<ENV>.env  (or use scripts/test.sh <ENV>)");
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(envVal));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public String getEnv() {
        return env;
    }
}