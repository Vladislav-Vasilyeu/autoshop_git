package by.ipprpo.autoshop_maven.service;

@FunctionalInterface
public interface NotificationService {
    void notifyCustomer(int orderId);
}
