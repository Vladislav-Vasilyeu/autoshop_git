package by.ipprpo.autoshop_maven.model;

public class RepairOrder {
    private final int id;
    private final Car car;
    private final Customer customer;
    private final int durationMinutes;
    private RepairStatus status = RepairStatus.CREATED;

    public RepairOrder(int id, Car car, Customer customer) {
        this(id, car, customer, 0);
    }

    public RepairOrder(int id, Car car, Customer customer, int durationMinutes) {
        this.id = id;
        this.car = car;
        this.customer = customer;
        this.durationMinutes = durationMinutes;
    }

    public int getId() { return id; }
    public Car getCar() { return car; }
    public Customer getCustomer() { return customer; }
    public int getDurationMinutes() { return durationMinutes; }
    public RepairStatus getStatus() { return status; }
    public void setStatus(RepairStatus value) { status = value; }

    public RepairOrder copy() {
        RepairOrder result = new RepairOrder(id, car, customer, durationMinutes);
        result.status = status;
        return result;
    }
}
