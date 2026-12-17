package by.ipprpo.autoshop_maven;

import by.ipprpo.autoshop_maven.model.Car;
import by.ipprpo.autoshop_maven.model.Customer;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.service.RepairService;
import by.ipprpo.autoshop_maven.repository.InMemoryRepairRepository;

public final class Main {
    private Main() { }

    public static void main(String[] args) throws Exception {
        RepairService service = new RepairService(new InMemoryRepairRepository());
        service.createOrder(new RepairOrder(1, new Car(1, "Toyota", "Camry"), new Customer(1, "Клиент")));
        service.startRepair(1);
        service.completeRepair(1);
        try {
            service.createOrder(null);
        } catch (IllegalArgumentException expected) {
            org.slf4j.LoggerFactory.getLogger(Main.class).info("Ожидаемый отказ: {}", expected.getMessage());
        }
    }
}
