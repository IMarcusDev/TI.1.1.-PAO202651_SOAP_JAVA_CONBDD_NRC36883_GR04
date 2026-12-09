package ec.edu.monster.config;

import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.Properties;

/**
 * Optional settings of the external exchange rates API, read from config.properties
 * (classpath). Every key has a default, so the file does not need them.
 */
public final class IntegrationConfig {
  private static final String CONFIG_FILE = "config.properties";
  private static final Properties PROPS = load();

  private IntegrationConfig() {
    // Utility class: only static methods, no instances
  }

  /** rates.baseUrl, default https://api.frankfurter.dev/v2 */
  public static String getRatesBaseUrl() {
    return get("rates.baseUrl", "https://api.frankfurter.dev/v2");
  }

  /** rates.connectTimeoutMs, default 3000 */
  public static Duration getConnectTimeout() {
    return Duration.ofMillis(getLong("rates.connectTimeoutMs", 3000));
  }

  /** rates.requestTimeoutMs, default 5000 */
  public static Duration getRequestTimeout() {
    return Duration.ofMillis(getLong("rates.requestTimeoutMs", 5000));
  }

  /** rates.cacheTtlMinutes, default 30 */
  public static Duration getCacheTtl() {
    return Duration.ofMinutes(getLong("rates.cacheTtlMinutes", 30));
  }

  private static String get(String key, String defaultValue) {
    String value = PROPS.getProperty(key);
    return value == null || value.isBlank() ? defaultValue : value.trim();
  }

  // A missing, non-numeric or non-positive value falls back to the default
  private static long getLong(String key, long defaultValue) {
    try {
      long value = Long.parseLong(get(key, String.valueOf(defaultValue)));
      return value > 0 ? value : defaultValue;
    } catch (NumberFormatException e) {
      return defaultValue;
    }
  }

  // Missing file means "use the defaults"; it is the same file WsConfig reads
  private static Properties load() {
    Properties props = new Properties();
    try (InputStream in = IntegrationConfig.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
      if (in != null) {
        props.load(in);
      }
    } catch (IOException e) {
      throw new IllegalStateException("Cannot read " + CONFIG_FILE, e);
    }
    return props;
  }
}
