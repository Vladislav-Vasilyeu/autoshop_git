package by.ipprpo.autoshop_maven.repository;

import by.ipprpo.autoshop_maven.model.RepairOrder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InMemoryRepairRepository implements RepairRepository {
    private final Map<Integer, RepairOrder> orders = new LinkedHashMap<>();

    @Override
    public synchronized void save(RepairOrder order) {
        orders.put(order.getId(), order.copy());
    }

    @Override
    public synchronized Optional<RepairOrder> findById(int id) {
        return Optional.ofNullable(orders.get(id)).map(RepairOrder::copy);
    }

    @Override
    public synchronized List<RepairOrder> findAll() {
        return orders.values().stream().map(RepairOrder::copy).toList();
    }
}
