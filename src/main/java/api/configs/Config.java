package api.configs;

import java.util.Properties;
import java.io.IOException;
import java.io.InputStream;

public class Config {
    private static final Config INSTANCE = new Config();
    private final Properties properties = new Properties();

    private Config() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new RuntimeException("config.properties not found in resources");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Fail to load config.properties", e);
        }
    }

    public static String getProperty(String key) {
        String override = switch (key) {
            case "apiBaseUrl" -> System.getenv("APIBASEURL");
            case "uiBaseUrl" -> System.getenv("UIBASEURL");
            case "uiRemote" -> System.getenv("SELENOID_URL");
            case "db.url" -> System.getenv("DB_URL");
            default -> null;
        };

        return override != null && !override.isBlank()
                ? override
                : INSTANCE.properties.getProperty(key);
    }
}