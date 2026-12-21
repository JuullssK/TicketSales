import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import config.ApplicationConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationTest {
    @TempDir
    Path directory;

    private Path config(String text) throws Exception {
        return Files.writeString(directory.resolve("config.properties"), text);
    }

    @Test
    void environmentsAndSystemProperty() throws Exception {
        var dev = ApplicationConfig.load(Path.of("config/dev.properties"));
        var test = ApplicationConfig.load(Path.of("config/test.properties"));
        assertEquals(3, dev.availableTickets());
        assertEquals(2, dev.maxTicketsPerOrder());
        assertEquals("test", test.environment());
        assertEquals(6, test.availableTickets());
        assertEquals(4, test.maxTicketsPerOrder());
        String previous = System.getProperty("app.config");
        try {
            System.setProperty("app.config", "config/dev.properties");
            assertEquals(dev, ApplicationConfig.load());
            System.setProperty("app.config", "config/test.properties");
            assertEquals(test, ApplicationConfig.load());
            System.clearProperty("app.config");
            assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load());
            System.setProperty("app.config", " ");
            assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load());
            System.setProperty("app.config", directory.resolve("missing").toString());
            assertThrows(java.io.IOException.class, () -> ApplicationConfig.load());
        } finally {
            if (previous == null) {
                System.clearProperty("app.config");
            } else {
                System.setProperty("app.config", previous);
            }
        }
    }

    @Test
    void invalidConfigurations() throws Exception {
        String valid = "app.environment=dev\ntickets.available=3\ntickets.max.per.order=2\n";
        for (String invalid : new String[] {
                valid.replace("tickets.available=3", "tickets.available=abc"),
                valid.replace("tickets.available=3", "tickets.available=-1"),
                valid.replace("tickets.max.per.order=2", "tickets.max.per.order=0"),
                valid.replace("tickets.max.per.order=2", "tickets.max.per.order=-2"),
                valid.replace("app.environment=dev", "app.environment=prod"),
                valid.replace("app.environment=dev", "app.environment="),
                valid.replace("tickets.available=3", "")}) {
            Path file = config(invalid);
            assertThrows(IllegalArgumentException.class, () -> ApplicationConfig.load(file));
        }
        assertThrows(java.io.IOException.class,
                () -> ApplicationConfig.load(directory.resolve("missing")));
        assertEquals(0, ApplicationConfig.load(config(valid.replace(
                "tickets.available=3", "tickets.available=0"))).availableTickets());
    }
}
