package by.ipprpo.autoshop_maven.service;

import by.ipprpo.autoshop_maven.config.ApplicationConfig;
import by.ipprpo.autoshop_maven.model.Car;
import by.ipprpo.autoshop_maven.model.Customer;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.model.RepairStatus;
import by.ipprpo.autoshop_maven.repository.InMemoryRepairRepository;
import by.ipprpo.autoshop_maven.repository.RepairRepository;
import by.ipprpo.autoshop_maven.monitoring.ApplicationMetrics;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReliabilityTest {
    private final String key = java.util.UUID.randomUUID().toString();
    private final ApplicationMetrics metrics = new ApplicationMetrics();
    private final InMemoryRepairRepository repository = new InMemoryRepairRepository();
    private RepairService service(int posts, int limit, NotificationService notification) {
        return new RepairService(repository, new ApplicationConfig("dev", posts, 30, 240, limit),
                metrics, notification, key);
    }
    private RepairService service() { return service(2, 10, id -> { }); }
    private RepairOrder order(int id) {
        return new RepairOrder(id, new Car(id, "Toyota", "Camry"), new Customer(id, "Клиент"));
    }
    private void unchangedAfterFailure(RepairService service, Runnable action) {
        int size = repository.findAll().size();
        double success = metrics.successfulOperations.count();
        double failed = metrics.errorOperations.count();
        assertThrows(RuntimeException.class, action::run);
        assertEquals(size, repository.findAll().size());
        assertEquals(success, metrics.successfulOperations.count());
        assertEquals(failed + 1, metrics.errorOperations.count());
    }
    @Test void noFreeWorkstations() {
        var s = service(); s.createOrder(order(1)); s.createOrder(order(2));
        unchangedAfterFailure(s, () -> s.createOrder(order(3)));
        assertEquals(RepairStatus.CREATED, s.getOrder(1).getStatus());
    }
    @Test void negativeDuration() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(order(1), -30));
    }
    @Test void zeroDuration() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(order(1), 0));
    }
    @Test void durationExceedsMaximum() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(order(1), 270));
    }
    @Test void durationNotSlotMultiple() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(order(1), 31));
    }
    @Test void maximumBookingsIndependentOfPostCount() {
        var s = service(3, 1, id -> { }); s.createOrder(order(1));
        unchangedAfterFailure(s, () -> s.createOrder(order(2)));
    }
    @Test void duplicateOrderDoesNotReplaceExisting() {
        var s = service(); s.createOrder(order(1)); s.startRepair(1, key);
        unchangedAfterFailure(s, () -> s.createOrder(order(1)));
        assertEquals(RepairStatus.IN_PROGRESS, s.getOrder(1).getStatus());
    }
    @Test void missingCar() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(new RepairOrder(1, null, new Customer(1, "A"))));
    }
    @Test void missingCustomer() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(new RepairOrder(1, new Car(1, "A", "B"), null)));
    }
    @Test void nullOrder() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(null));
    }
    @Test void invalidId() {
        var s = service(); unchangedAfterFailure(s, () -> s.createOrder(order(0)));
    }
    @Test void missingOrder() {
        var s = service(); unchangedAfterFailure(s, () -> s.startRepair(999, key));
    }
    @Test void cannotCompleteNewOrder() {
        var s = service(); s.createOrder(order(1));
        unchangedAfterFailure(s, () -> s.completeRepair(1, key));
        assertEquals(RepairStatus.CREATED, s.getOrder(1).getStatus());
    }
    @Test void invalidKeyCannotChangeStatus() {
        var s = service(); s.createOrder(order(1));
        unchangedAfterFailure(s, () -> s.startRepair(1, "wrong"));
        unchangedAfterFailure(s, () -> s.startRepair(1));
        assertEquals(RepairStatus.CREATED, s.getOrder(1).getStatus());
    }
    @Test void notificationFailureRetainsBookingAndAllowsNextOperation() {
        var s = service(2, 10, id -> { throw new UnsupportedOperationException("Notification unavailable"); });
        s.createOrder(order(1));
        assertEquals(RepairStatus.CREATED, s.getOrder(1).getStatus());
        assertEquals(1, metrics.notificationErrors.count());
        assertEquals(1, metrics.errors.count());
        assertEquals(0, metrics.errorOperations.count());
        s.createOrder(order(2));
        assertEquals(2, metrics.repairOrders.count());
        assertEquals(2, metrics.successfulOperations.count());
    }
    @Test void minimumAndMaximumDurationAccepted() {
        var s = service(); s.createOrder(order(1), 30); s.createOrder(order(2), 240);
        assertEquals(30, s.getOrder(1).getDurationMinutes());
        assertEquals(240, s.getOrder(2).getDurationMinutes());
    }
    @Test void completionFreesCapacityAndRecoveryAfterRejection() {
        var s = service(1, 10, id -> { }); s.createOrder(order(1));
        unchangedAfterFailure(s, () -> s.createOrder(order(2)));
        s.startRepair(1, key); s.completeRepair(1, key); s.createOrder(order(2));
        assertEquals(RepairStatus.CREATED, s.getOrder(2).getStatus());
        assertEquals(metrics.operations.count(), metrics.successfulOperations.count() + metrics.errorOperations.count());
    }
    @Test void cancellationFreesCapacity() {
        var s = service(1, 10, id -> { }); s.createOrder(order(1)); s.cancelRepair(1, key); s.createOrder(order(2));
        assertEquals(2, repository.findAll().size());
    }
    @Test void failedSaveDoesNotChangeStoredStatus() {
        repository.save(order(1));
        RepairRepository failing = new RepairRepository() {
            public void save(RepairOrder order) { throw new UnsupportedOperationException("Storage unavailable"); }
            public Optional<RepairOrder> findById(int id) { return repository.findById(id); }
            public List<RepairOrder> findAll() { return repository.findAll(); }
        };
        var s = new RepairService(failing, new ApplicationConfig("dev", 2, 30, 240, 10), metrics, id -> { }, key);
        unchangedAfterFailure(s, () -> s.startRepair(1, key));
        assertEquals(RepairStatus.CREATED, repository.findById(1).orElseThrow().getStatus());
    }
    @Test void returnedSnapshotDoesNotMutateRepository() {
        var s = service(); s.createOrder(order(1)); s.getOrder(1).setStatus(RepairStatus.COMPLETED);
        assertEquals(RepairStatus.CREATED, s.getOrder(1).getStatus());
    }
}
