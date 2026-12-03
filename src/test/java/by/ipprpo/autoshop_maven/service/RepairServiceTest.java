package by.ipprpo.autoshop_maven.service;

import by.ipprpo.autoshop_maven.model.Car;
import by.ipprpo.autoshop_maven.model.Customer;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.model.RepairStatus;
import by.ipprpo.autoshop_maven.repository.RepairRepository;
import by.ipprpo.autoshop_maven.repository.InMemoryRepairRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import by.ipprpo.autoshop_maven.monitoring.ApplicationMetrics;

class RepairServiceTest {

    @Test
    void shouldCreateAndStartRepair() {

        RepairService service =
                createService();

        RepairOrder order =
                createOrder(1);

        service.createOrder(order);

        service.startRepair(1);

        assertEquals(
                RepairStatus.IN_PROGRESS,
                service.getOrder(1).getStatus()
        );
    }

    @Test
    void shouldCompleteRepairAfterItWasStarted() {

        RepairService service =
                createService();

        RepairOrder order =
                createOrder(1);

        service.createOrder(order);

        service.startRepair(1);

        service.completeRepair(1);

        assertEquals(
                RepairStatus.COMPLETED,
                service.getOrder(1).getStatus()
        );
    }

    @Test
    void shouldNotCompleteRepairBeforeItWasStarted() {

        RepairService service =
                createService();

        RepairOrder order =
                createOrder(1);

        service.createOrder(order);

        assertThrows(
                IllegalStateException.class,
                () -> service.completeRepair(1)
        );
    }

    @Test
    void shouldCancelRepairBeforeItWasStarted() {

        RepairService service = createService();

        RepairOrder order = createOrder(1);

        service.createOrder(order);

        service.cancelRepair(1);

        assertEquals(
                RepairStatus.CANCELLED,
                service.getOrder(1).getStatus()
        );
    }

    @Test
    void shouldNotStartCancelledRepair() {

        RepairService service = createService();

        RepairOrder order = createOrder(1);

        service.createOrder(order);

        service.cancelRepair(1);

        assertThrows(
                IllegalStateException.class,
                () -> service.startRepair(1)
        );

        assertEquals(
                RepairStatus.CANCELLED,
                service.getOrder(1).getStatus()
        );
    }

    @Test
    void shouldRejectNullOrder() {

        RepairService service = createService();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createOrder(null)
        );
    }

    @Test
    void shouldLogErrorWhenOrderSavingFails() {

        RepairRepository failingRepository = new RepairRepository() {

            @Override
            public void save(RepairOrder order) {
                throw new RuntimeException("Ошибка тестового сохранения");
            }

            @Override
            public java.util.Optional<RepairOrder> findById(int id) {
                return java.util.Optional.empty();
            }

            @Override
            public java.util.List<RepairOrder> findAll() {
                return java.util.Collections.emptyList();
            }
        };

        RepairService service = new RepairService(failingRepository);

        assertThrows(
                RuntimeException.class,
                () -> service.createOrder(createOrder(1))
        );
    }

    @Test
    void shouldIncrementMetricsOnSuccessfulOrder() {

        RepairService service = createService();

        double operationsBefore =
                ApplicationMetrics.operations.count();

        double successBefore =
                ApplicationMetrics.successfulOperations.count();

        double errorsBefore =
                ApplicationMetrics.errorOperations.count();

        double ordersBefore =
                ApplicationMetrics.repairOrders.count();

        service.createOrder(createOrder(1));

        assertEquals(
                operationsBefore + 1,
                ApplicationMetrics.operations.count()
        );

        assertEquals(
                successBefore + 1,
                ApplicationMetrics.successfulOperations.count()
        );

        assertEquals(
                errorsBefore,
                ApplicationMetrics.errorOperations.count()
        );

        assertEquals(
                ordersBefore + 1,
                ApplicationMetrics.repairOrders.count()
        );
    }

    @Test
    void shouldIncrementMetricsOnFailedOrder() {

        RepairService service = createService();

        double operationsBefore =
                ApplicationMetrics.operations.count();

        double successBefore =
                ApplicationMetrics.successfulOperations.count();

        double errorsBefore =
                ApplicationMetrics.errorOperations.count();

        double ordersBefore =
                ApplicationMetrics.repairOrders.count();

        assertThrows(
                IllegalArgumentException.class,
                () -> service.createOrder(null)
        );

        assertEquals(
                operationsBefore + 1,
                ApplicationMetrics.operations.count()
        );

        assertEquals(
                successBefore,
                ApplicationMetrics.successfulOperations.count()
        );

        assertEquals(
                errorsBefore + 1,
                ApplicationMetrics.errorOperations.count()
        );

        assertEquals(
                ordersBefore,
                ApplicationMetrics.repairOrders.count()
        );
    }

    private RepairService createService() {

        return new RepairService(
                new InMemoryRepairRepository()
        );
    }

    private RepairOrder createOrder(int id) {

        return new RepairOrder(
                id,

                new Car(
                        1,
                        "Toyota",
                        "Camry"
                ),

                new Customer(
                        1,
                        "Иван Иванов"
                )
        );
    }
}