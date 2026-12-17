package by.ipprpo.autoshop_maven.service;

import by.ipprpo.autoshop_maven.config.ApplicationConfig;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.model.RepairStatus;
import by.ipprpo.autoshop_maven.repository.RepairRepository;
import by.ipprpo.autoshop_maven.monitoring.ApplicationMetrics;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RepairService {
    private static final Logger LOG = LoggerFactory.getLogger(RepairService.class);
    private final RepairRepository repository;
    private final ApplicationConfig config;
    private final ApplicationMetrics metrics;
    private final NotificationService notifications;
    private final String statusKey;

    // Compatibility constructor for the business tests from previous laboratories.
    public RepairService(RepairRepository repository) {
        this(repository, new ApplicationConfig("dev", 2, 30, 240, 10),
                new ApplicationMetrics(), id -> { }, null);
    }

    public RepairService(RepairRepository repository, ApplicationConfig config,
                         ApplicationMetrics metrics, NotificationService notifications, String statusKey) {
        this.repository = Objects.requireNonNull(repository);
        this.config = Objects.requireNonNull(config);
        this.metrics = Objects.requireNonNull(metrics);
        this.notifications = Objects.requireNonNull(notifications);
        this.statusKey = statusKey;
    }

    public ApplicationMetrics metrics() {
        return metrics;
    }

    private void operation(Runnable action) {
        long start = System.nanoTime();
        metrics.operations.increment();
        try {
            action.run();
            metrics.successfulOperations.increment();
        } catch (IllegalArgumentException | IllegalStateException | SecurityException e) {
            metrics.errorOperations.increment();
            metrics.errors.increment();
            LOG.warn("Operation rejected: {}", e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            metrics.errorOperations.increment();
            metrics.errors.increment();
            LOG.error("Operation failed", e);
            throw e;
        } finally {
            metrics.duration.record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
        }
    }

    public void createOrder(RepairOrder order) {
        createOrder(order, config.slotMinutes());
    }

    public synchronized void createOrder(RepairOrder order, int durationMinutes) {
        operation(() -> {
            LOG.info("Creating repair order, duration={} min", durationMinutes);
            if (order == null || order.getId() <= 0 || order.getCar() == null || order.getCustomer() == null) {
                throw new IllegalArgumentException("Invalid order data");
            }
            if (order.getStatus() != RepairStatus.CREATED) {
                throw new IllegalArgumentException("New order must have CREATED status");
            }
            if (durationMinutes <= 0 || durationMinutes > config.maxDurationMinutes()
                    || durationMinutes % config.slotMinutes() != 0) {
                throw new IllegalArgumentException("Duration must be a positive slot multiple, <= max.duration.minutes");
            }
            if (repository.findById(order.getId()).isPresent()) {
                throw new IllegalStateException("Duplicate order ID");
            }
            long active = repository.findAll().stream().filter(this::active).count();
            if (active >= config.maxBookings()) {
                throw new IllegalStateException("Maximum active bookings reached");
            }
            if (active >= config.workstations()) {
                throw new IllegalStateException("No free workstations");
            }
            RepairOrder saved = new RepairOrder(order.getId(), order.getCar(), order.getCustomer(), durationMinutes);
            repository.save(saved);
            metrics.repairOrders.increment();
            LOG.info("Repair order {} created", saved.getId());
            try {
                notifications.notifyCustomer(saved.getId());
            } catch (RuntimeException e) {
                metrics.notificationErrors.increment();
                metrics.errors.increment();
                LOG.error("Notification failed for order {}; booking retained", saved.getId(), e);
            }
        });
    }

    private boolean active(RepairOrder order) {
        return order.getStatus() == RepairStatus.CREATED || order.getStatus() == RepairStatus.IN_PROGRESS;
    }

    private void authorize(String key) {
        if (statusKey != null && !statusKey.equals(key)) {
            throw new SecurityException("Status access denied");
        }
    }

    private synchronized void transition(int id, RepairStatus expected, RepairStatus next, String key) {
        operation(() -> {
            authorize(key);
            RepairOrder order = getOrder(id);
            if (order.getStatus() != expected) {
                throw new IllegalStateException("Invalid repair transition: " + order.getStatus() + " -> " + next);
            }
            RepairOrder updated = order.copy();
            updated.setStatus(next);
            repository.save(updated);
            LOG.info("Order {} status={}", id, next);
        });
    }

    public void startRepair(int id) { startRepair(id, null); }
    public void completeRepair(int id) { completeRepair(id, null); }
    public void cancelRepair(int id) { cancelRepair(id, null); }
    public void startRepair(int id, String key) { transition(id, RepairStatus.CREATED, RepairStatus.IN_PROGRESS, key); }
    public void completeRepair(int id, String key) { transition(id, RepairStatus.IN_PROGRESS, RepairStatus.COMPLETED, key); }
    public void cancelRepair(int id, String key) { transition(id, RepairStatus.CREATED, RepairStatus.CANCELLED, key); }

    public RepairOrder getOrder(int id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
    }
}
