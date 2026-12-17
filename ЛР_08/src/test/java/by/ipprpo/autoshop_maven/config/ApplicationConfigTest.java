package by.ipprpo.autoshop_maven.config;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ApplicationConfigTest {
    @TempDir Path temp;

    private Path config(String changes) throws Exception {
        Path file = temp.resolve("app.properties");
        Files.writeString(file, "app.environment=dev\nworkstations=2\nslot.minutes=30\n"
                + "max.duration.minutes=240\nmax.bookings=10\n" + changes);
        return file;
    }

    @Test void loadsBothEnvironments() throws Exception {
        var dev = ApplicationConfig.load(Path.of("config/dev.properties"));
        var test = ApplicationConfig.load(Path.of("config/test.properties"));
        assertEquals(2, dev.workstations());
        assertEquals(30, dev.slotMinutes());
        assertEquals(3, test.workstations());
        assertEquals(60, test.slotMinutes());
    }
    @Test void rejectsMissingFile() {
        assertThrows(java.io.IOException.class, () -> ApplicationConfig.load(temp.resolve("absent")));
    }
    @Test void rejectsMissingParameter() throws Exception {
        Path file = config("slot.minutes=\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
    @Test void rejectsTextInsteadOfNumber() throws Exception {
        Path file = config("workstations=abc\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
    @Test void rejectsZeroWorkstations() throws Exception {
        Path file = config("workstations=0\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
    @Test void rejectsNegativeSlot() throws Exception {
        Path file = config("slot.minutes=-1\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
    @Test void rejectsUnknownEnvironment() throws Exception {
        Path file = config("app.environment=production\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
    @Test void rejectsMaximumBelowSlot() throws Exception {
        Path file = config("max.duration.minutes=10\n");
        assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
    }
}
