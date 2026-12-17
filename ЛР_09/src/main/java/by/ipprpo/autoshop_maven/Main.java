package by.ipprpo.autoshop_maven;

import by.ipprpo.autoshop_maven.config.ApplicationConfig;
import by.ipprpo.autoshop_maven.model.Car;
import by.ipprpo.autoshop_maven.model.Customer;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.repository.InMemoryRepairRepository;
import by.ipprpo.autoshop_maven.service.RepairService;
import by.ipprpo.autoshop_maven.monitoring.ApplicationMetrics;
import by.ipprpo.autoshop_maven.monitoring.MetricsServer;
import java.nio.file.Path;
import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Main {
    private static final Logger LOG = LoggerFactory.getLogger(Main.class);
    private Main() { }

    public static void main(String[] args) {
        try {
            run(args);
        } catch (Exception e) {
            LOG.error("Startup/scenario failed: {}", e.getMessage());
            System.exit(1);
        }
    }

    private static void run(String[] args) throws Exception {
        String file = System.getProperty("app.config");
        if (file == null || file.isBlank()) {
            throw new IllegalArgumentException("Use -Dapp.config=config/dev.properties");
        }
        ApplicationConfig config = ApplicationConfig.load(Path.of(file));
        String key = System.getenv("APP_STATUS_KEY");
        if (key == null || key.isBlank()) {
            throw new IllegalArgumentException("APP_STATUS_KEY is required");
        }
        LOG.info("Environment={}, workstations={}, standard slot={} min",
                config.environment(), config.workstations(), config.slotMinutes());
        try (ApplicationMetrics metrics = new ApplicationMetrics()) {
            Runnable demo = () -> scenario(config, metrics, key);
            demo.run();
            if (Arrays.asList(args).contains("--serve")) {
                int port = Integer.getInteger("metrics.port", 8081);
                try (MetricsServer server = new MetricsServer(metrics, port, demo)) {
                    LOG.info("Metrics endpoint http://127.0.0.1:{}/metrics; POST /demo repeats scenario", server.port());
                    new java.util.concurrent.CountDownLatch(1).await();
                }
            }
        }
    }

    private static void scenario(ApplicationConfig config, ApplicationMetrics metrics, String key) {
        RepairService service = new RepairService(new InMemoryRepairRepository(), config, metrics,
                id -> LOG.info("Notification for order {} delivered", id), key);
        int capacity = Math.min(config.workstations(), config.maxBookings());
        for (int id = 1; id <= capacity; id++) {
            service.createOrder(order(id));
        }
        require(service.getOrder(1).getDurationMinutes() == config.slotMinutes(), "Configured slot not applied");
        expectFailure(() -> service.createOrder(order(capacity + 1)), IllegalStateException.class);
        expectFailure(() -> service.createOrder(null), IllegalArgumentException.class);
        expectFailure(() -> service.completeRepair(1, key), IllegalStateException.class);
        expectFailure(() -> service.startRepair(1, ""), SecurityException.class);
        service.startRepair(1, key);
        service.completeRepair(1, key);
        service.createOrder(order(capacity + 1));
        RepairService failingNotifications = new RepairService(new InMemoryRepairRepository(), config, metrics,
                id -> { throw new UnsupportedOperationException("Simulated notification outage"); }, key);
        failingNotifications.createOrder(order(100));
        require(failingNotifications.getOrder(100).getId() == 100, "Booking lost after notification failure");
        LOG.info("DEMO_OK environment={} capacity={} duration={} min; capacity released after completion",
                config.environment(), capacity, service.getOrder(capacity + 1).getDurationMinutes());
    }

    private static RepairOrder order(int id) {
        return new RepairOrder(id, new Car(id, "Toyota", "Camry"), new Customer(id, "Клиент"));
    }

    private static void expectFailure(Runnable action, Class<? extends RuntimeException> expected) {
        try {
            action.run();
        } catch (RuntimeException e) {
            if (expected.isInstance(e)) {
                return;
            }
            throw e;
        }
        throw new IllegalStateException("Expected refusal was not raised");
    }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalStateException(message);
        }
    }
}
