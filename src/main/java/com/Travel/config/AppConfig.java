package com.Travel.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Central application configuration loader.
 * <p>
 * Loads key-value settings from a properties file specified by the
 * {@code TRAVEL_CONFIG_PATH} (or {@code CONFIG_FILE}) environment variable, or
 * falls back to {@code config.properties} on the application classpath.
 * Individual lookups also check matching process environment variables first so
 * deployments can override settings without modifying packaged files.
 * </p>
 */
public final class AppConfig {

    private static final Logger LOGGER = Logger.getLogger(AppConfig.class.getName());
    private static final String CLASSPATH_CONFIG = "config.properties";
    private static final String ENV_CONFIG_PATH = "TRAVEL_CONFIG_PATH";
    private static final String ALT_ENV_CONFIG_PATH = "CONFIG_FILE";
    private static final String DEFAULT_GEMINI_MODEL = "gemini-2.5-flash";

    private static volatile Properties properties = loadProperties();

    private AppConfig() {
        // Utility class; prevent instantiation
    }

    /**
     * Reloads configuration from the environment-specified file path or classpath.
     */
    public static synchronized void reload() {
        properties = loadProperties();
    }

    /**
     * Loads configuration properties from the supplied input stream.
     * Primarily useful in unit tests to supply isolated configuration values.
     *
     * @param inputStream stream containing key-value properties
     * @throws IOException if reading the stream fails
     */
    public static synchronized void loadFromStream(InputStream inputStream) throws IOException {
        Properties props = new Properties();
        if (inputStream != null) {
            props.load(inputStream);
        }
        properties = props;
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        String externalPath = firstNonBlank(System.getenv(ENV_CONFIG_PATH), System.getenv(ALT_ENV_CONFIG_PATH));

        if (externalPath != null) {
            Path path = Paths.get(externalPath);
            if (Files.isReadable(path)) {
                try (InputStream in = Files.newInputStream(path)) {
                    props.load(in);
                    return props;
                } catch (IOException e) {
                    LOGGER.log(Level.WARNING, "Failed to read config file from environment path: " + externalPath, e);
                }
            } else {
                LOGGER.log(Level.WARNING, "Configured external config path is not readable: " + externalPath);
            }
        }

        try (InputStream in = AppConfig.class.getClassLoader().getResourceAsStream(CLASSPATH_CONFIG)) {
            if (in != null) {
                props.load(in);
            } else {
                LOGGER.log(Level.INFO, "config.properties not found on classpath; relying on environment variables.");
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to load config.properties from classpath.", e);
        }
        return props;
    }

    /**
     * Retrieves a configuration value by key, checking environment variables first
     * and then loaded properties.
     *
     * @param key configuration key name
     * @return trimmed configuration value, or {@code null} if not set
     */
    public static String get(String key) {
        if (key == null || key.isBlank()) {
            return null;
        }
        String envVal = System.getenv(key);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = properties.getProperty(key);
        if (propVal != null && !propVal.isBlank()) {
            return propVal.trim();
        }
        return null;
    }

    /**
     * Retrieves a configuration value by key, returning {@code defaultValue} if missing or blank.
     *
     * @param key          configuration key name
     * @param defaultValue fallback value if key is unset
     * @return configuration value or {@code defaultValue}
     */
    public static String get(String key, String defaultValue) {
        String val = get(key);
        return val != null ? val : defaultValue;
    }

    /**
     * Returns the configured JDBC URL for MySQL.
     *
     * @return database URL, or {@code null} if unconfigured
     */
    public static String getDbUrl() {
        return get("DB_URL");
    }

    /**
     * Returns the configured database username.
     *
     * @return database username, or {@code null} if unconfigured
     */
    public static String getDbUser() {
        return get("DB_USER");
    }

    /**
     * Returns the configured database password.
     * Supports an explicitly empty password if {@code DB_PASSWORD} is defined.
     *
     * @return database password, or {@code null} if the key is not defined
     */
    public static String getDbPassword() {
        String envVal = System.getenv("DB_PASSWORD");
        if (envVal != null) {
            return envVal;
        }
        return properties.getProperty("DB_PASSWORD");
    }

    /**
     * Returns the configured Gemini API key.
     *
     * @return Gemini API key, or {@code null} if unconfigured
     */
    public static String getGeminiApiKey() {
        return get("GEMINI_API_KEY");
    }

    /**
     * Returns the configured Gemini model name, defaulting to {@code gemini-2.5-flash}
     * when {@code GEMINI_MODEL} is not explicitly configured.
     *
     * @return Gemini model identifier
     */
    public static String getGeminiModel() {
        return get("GEMINI_MODEL", DEFAULT_GEMINI_MODEL);
    }

    /**
     * Returns the configured Razorpay public Key ID.
     *
     * @return Razorpay key ID, or {@code null} if unconfigured
     */
    public static String getRazorpayKeyId() {
        return get("RAZORPAY_KEY_ID");
    }

    /**
     * Returns the configured Razorpay secret key.
     *
     * @return Razorpay key secret, or {@code null} if unconfigured
     */
    public static String getRazorpayKeySecret() {
        return get("RAZORPAY_KEY_SECRET");
    }

    /**
     * Returns the configured Google OAuth Client ID.
     *
     * @return Google client ID, or {@code null} if unconfigured
     */
    public static String getGoogleClientId() {
        return get("GOOGLE_CLIENT_ID");
    }

    private static String firstNonBlank(String a, String b) {
        if (a != null && !a.isBlank()) {
            return a.trim();
        }
        if (b != null && !b.isBlank()) {
            return b.trim();
        }
        return null;
    }
}
