package by.ipprpo.autoshop_maven.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public record ApplicationConfig(String environment, int workstations, int slotMinutes,
                                int maxDurationMinutes, int maxBookings) {
    public ApplicationConfig {
        if (!"dev".equals(environment) && !"test".equals(environment)) {
            throw new IllegalArgumentException("app.environment must be dev or test");
        }
        if (workstations < 1 || workstations > 100) {
            throw new IllegalArgumentException("workstations must be in [1,100]");
        }
        if (slotMinutes < 1 || slotMinutes > 240) {
            throw new IllegalArgumentException("slot.minutes must be in [1,240]");
        }
        if (maxDurationMinutes < slotMinutes || maxDurationMinutes > 1440) {
            throw new IllegalArgumentException("max.duration.minutes must be in [slot.minutes,1440]");
        }
        if (maxBookings < 1 || maxBookings > 10000) {
            throw new IllegalArgumentException("max.bookings must be in [1,10000]");
        }
    }

    public static ApplicationConfig load(Path file) throws IOException {
        Properties p = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(reader);
        }
        return new ApplicationConfig(required(p, "app.environment"), number(p, "workstations"),
                number(p, "slot.minutes"), number(p, "max.duration.minutes"), number(p, "max.bookings"));
    }

    private static String required(Properties p, String key) {
        String value = p.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Missing configuration: " + key);
        }
        return value.trim();
    }

    private static int number(Properties p, String key) {
        try {
            return Integer.parseInt(required(p, key));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Configuration must be integer: " + key, e);
        }
    }
}
