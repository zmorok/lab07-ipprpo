package config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;

public class ApplicationConfig {
    private static final Logger logger = LoggerFactory.getLogger(ApplicationConfig.class);

    public static final double DEFAULT_PROMO_DISCOUNT = 15.0;
    private static final Set<String> ALLOWED_ENVS = Set.of("dev", "test");

    private final String environment;
    private final double minOrderAmount;
    private final double deliveryCost;
    private final double adminPromoDiscount;
    private final String adminPromoSecret;

    public ApplicationConfig(
            String environment,
            double minOrderAmount,
            double deliveryCost,
            double adminPromoDiscount,
            String adminPromoSecret) {
        String env = environment == null ? "" : environment.trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_ENVS.contains(env)) {
            throw fail("Недопустимое окружение '" + environment + "'. Ожидается dev или test.");
        }
        if (Double.isNaN(minOrderAmount) || Double.isInfinite(minOrderAmount) || minOrderAmount <= 0) {
            throw fail("Параметр 'order.min.amount' должен быть больше 0: " + minOrderAmount);
        }
        if (Double.isNaN(deliveryCost) || Double.isInfinite(deliveryCost) || deliveryCost < 0) {
            throw fail("Параметр 'delivery.cost' не может быть отрицательным: " + deliveryCost);
        }
        if (Double.isNaN(adminPromoDiscount) || Double.isInfinite(adminPromoDiscount)
                || adminPromoDiscount <= 0 || adminPromoDiscount >= 100) {
            throw fail("Параметр 'admin.promo.discount' должен быть в (0, 100): " + adminPromoDiscount);
        }

        this.environment = env;
        this.minOrderAmount = minOrderAmount;
        this.deliveryCost = deliveryCost;
        this.adminPromoDiscount = adminPromoDiscount;
        this.adminPromoSecret = (adminPromoSecret == null || adminPromoSecret.isBlank()) ? null : adminPromoSecret.trim();
    }

    public static ApplicationConfig load() {
        String path = System.getProperty("app.config");
        if (path == null || path.isBlank()) {
            path = System.getenv("APP_CONFIG");
        }
        if (path == null || path.isBlank()) {
            throw fail("Не задан путь к конфигурации (-Dapp.config или APP_CONFIG).");
        }
        String secret = System.getProperty("admin.promo.secret");
        if (secret == null || secret.isBlank()) {
            secret = System.getenv("ADMIN_PROMO_SECRET");
        }
        return load(Path.of(path.trim()), secret);
    }

    public static ApplicationConfig load(Path path, String secret) {
        if (path == null || !Files.isRegularFile(path)) {
            throw fail("Файл конфигурации не найден: " + path);
        }

        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            props.load(reader);
        } catch (IOException e) {
            logger.error("Ошибка чтения файла конфигурации: {}", path, e);
            throw new IllegalArgumentException("Ошибка чтения файла конфигурации: " + path, e);
        }

        String env = requireString(props, "app.environment");
        double minAmount = requireDouble(props, "order.min.amount");
        double delivery = requireDouble(props, "delivery.cost");

        String rawDiscount = props.getProperty("admin.promo.discount");
        double discount = (rawDiscount == null || rawDiscount.isBlank())
                ? DEFAULT_PROMO_DISCOUNT
                : parseDouble("admin.promo.discount", rawDiscount);

        ApplicationConfig config = new ApplicationConfig(env, minAmount, delivery, discount, secret);
        logger.info("Конфигурация загружена [env={}, minOrder={}, delivery={}, discount={}%, secretSet={}]",
                config.environment, config.minOrderAmount, config.deliveryCost,
                config.adminPromoDiscount, config.hasAdminPromoSecret());
        return config;
    }

    private static String requireString(Properties props, String key) {
        String value = props.getProperty(key);
        if (value == null || value.isBlank()) {
            throw fail("Отсутствует обязательный параметр: " + key);
        }
        return value.trim();
    }

    private static double requireDouble(Properties props, String key) {
        return parseDouble(key, requireString(props, key));
    }

    private static double parseDouble(String key, String raw) {
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            throw fail("Параметр '" + key + "' должен быть числом: " + raw);
        }
    }

    private static IllegalArgumentException fail(String message) {
        logger.error(message);
        return new IllegalArgumentException(message);
    }

    public String getEnvironment() {
        return environment;
    }

    public double getMinOrderAmount() {
        return minOrderAmount;
    }

    public double getDeliveryCost() {
        return deliveryCost;
    }

    public double getAdminPromoDiscount() {
        return adminPromoDiscount;
    }

    public String getAdminPromoSecret() {
        return adminPromoSecret;
    }

    public boolean hasAdminPromoSecret() {
        return adminPromoSecret != null;
    }

    public boolean isValidAdminSecret(String providedSecret) {
        return hasAdminPromoSecret()
                && providedSecret != null
                && !providedSecret.isBlank()
                && adminPromoSecret.equals(providedSecret.trim());
    }
}
