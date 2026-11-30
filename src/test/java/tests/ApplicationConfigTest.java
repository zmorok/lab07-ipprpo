package tests;

import config.ApplicationConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ApplicationConfigTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void clearSystemProperties() {
        System.clearProperty("app.config");
        System.clearProperty("admin.promo.secret");
    }

    @Test
    void loadDevAndTestConfigs_DifferInParameters() {
        ApplicationConfig devConfig = ApplicationConfig.load(Path.of("config", "dev.properties"), "secret-dev");
        ApplicationConfig testConfig = ApplicationConfig.load(Path.of("config", "test.properties"), "secret-test");

        assertEquals("dev", devConfig.getEnvironment());
        assertEquals("test", testConfig.getEnvironment());
        assertNotEquals(devConfig.getMinOrderAmount(), testConfig.getMinOrderAmount());
        assertNotEquals(devConfig.getDeliveryCost(), testConfig.getDeliveryCost());
        assertTrue(devConfig.isValidAdminSecret("secret-dev"));
        assertFalse(devConfig.isValidAdminSecret("wrong"));
    }

    @Test
    void load_UsesSystemProperty() {
        System.setProperty("app.config", Path.of("config", "dev.properties").toString());
        System.setProperty("admin.promo.secret", "dummy-token");

        ApplicationConfig config = ApplicationConfig.load();

        assertEquals("dev", config.getEnvironment());
        assertTrue(config.hasAdminPromoSecret());
        assertTrue(config.isValidAdminSecret("dummy-token"));
    }

    @Test
    void load_MissingFile_ThrowsException() {
        Path missing = tempDir.resolve("nonexistent.properties");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(missing, null);
        });
        assertTrue(ex.getMessage().contains("не найден"));
    }

    @Test
    void load_MissingRequiredParam_ThrowsException() throws IOException {
        Path file = writeProperties("missing-min.properties",
                "app.environment=dev\n"
                        + "delivery.cost=50.0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
        assertTrue(ex.getMessage().contains("order.min.amount"));
    }

    @Test
    void load_NonNumericValue_ThrowsException() throws IOException {
        Path file = writeProperties("non-numeric.properties",
                "app.environment=dev\n"
                        + "order.min.amount=abc\n"
                        + "delivery.cost=50.0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
        assertTrue(ex.getMessage().contains("order.min.amount"));
    }

    @Test
    void load_NegativeDeliveryCost_ThrowsException() throws IOException {
        Path file = writeProperties("negative-delivery.properties",
                "app.environment=dev\n"
                        + "order.min.amount=100.0\n"
                        + "delivery.cost=-10.0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
        assertTrue(ex.getMessage().contains("delivery.cost"));
    }

    @Test
    void load_ZeroMinOrderAmount_ThrowsException() throws IOException {
        Path file = writeProperties("zero-min.properties",
                "app.environment=dev\n"
                        + "order.min.amount=0\n"
                        + "delivery.cost=50.0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
        assertTrue(ex.getMessage().contains("order.min.amount"));
    }

    @Test
    void load_UnsupportedEnvironment_ThrowsException() throws IOException {
        Path file = writeProperties("bad-env.properties",
                "app.environment=prod\n"
                        + "order.min.amount=100.0\n"
                        + "delivery.cost=50.0\n");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
        assertTrue(ex.getMessage().contains("prod"));
    }

    @Test
    void load_OptionalDiscountOmitted_UsesDefault() throws IOException {
        Path file = writeProperties("defaults.properties",
                "app.environment=dev\n"
                        + "order.min.amount=120.0\n"
                        + "delivery.cost=40.0\n");

        ApplicationConfig config = ApplicationConfig.load(file, null);

        assertEquals(ApplicationConfig.DEFAULT_PROMO_DISCOUNT, config.getAdminPromoDiscount(), 0.001);
    }

    @Test
    void load_InvalidOptionalDiscount_ThrowsException() throws IOException {
        Path file = writeProperties("invalid-discount.properties",
                "app.environment=dev\n"
                        + "order.min.amount=100.0\n"
                        + "delivery.cost=50.0\n"
                        + "admin.promo.discount=150.0\n");

        assertThrows(IllegalArgumentException.class, () -> {
            ApplicationConfig.load(file, null);
        });
    }

    private Path writeProperties(String fileName, String content) throws IOException {
        Path path = tempDir.resolve(fileName);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path;
    }
}
