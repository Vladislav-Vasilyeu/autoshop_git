package by.ipprpo.autoshop_maven;

import by.ipprpo.autoshop_maven.model.Car;
import by.ipprpo.autoshop_maven.model.Customer;
import by.ipprpo.autoshop_maven.model.RepairOrder;
import by.ipprpo.autoshop_maven.repository.InMemoryRepairRepository;
import by.ipprpo.autoshop_maven.service.RepairService;
import by.ipprpo.autoshop_maven.monitoring.MetricsServer;

import java.io.IOException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) throws IOException {

        MetricsServer.start();

        RepairService service =
                new RepairService(
                        new InMemoryRepairRepository()
                );

        Scanner scanner = new Scanner(System.in);

        int orderId = 1;

        while (true) {

            System.out.println();
            System.out.println("===== AUTOSHOP =====");
            System.out.println("1. Создать заказ");
            System.out.println("2. Создать ошибочный заказ");
            System.out.println("3. Выполнить полный цикл ремонта");
            System.out.println("0. Выход");
            System.out.print("Выберите действие: ");

            String choice = scanner.nextLine();

            switch (choice) {

                case "1":

                    service.createOrder(createOrder(orderId));

                    System.out.println(
                            "Заказ №" + orderId + " создан."
                    );

                    orderId++;
                    break;

                case "2":

                    try {
                        service.createOrder(null);
                    } catch (IllegalArgumentException e) {
                        System.out.println(
                                "Ошибка: " + e.getMessage()
                        );
                    }

                    break;

                case "3":

                    service.createOrder(createOrder(orderId));

                    System.out.println("Заказ создан.");

                    System.out.println(
                            "Статус: "
                                    + service.getOrder(orderId).getStatus()
                    );

                    service.startRepair(orderId);

                    System.out.println("Ремонт начат.");

                    System.out.println(
                            "Статус: "
                                    + service.getOrder(orderId).getStatus()
                    );

                    service.completeRepair(orderId);

                    System.out.println("Ремонт завершён.");

                    System.out.println(
                            "Статус: "
                                    + service.getOrder(orderId).getStatus()
                    );

                    orderId++;
                    break;

                case "0":

                    scanner.close();
                    System.out.println("Приложение завершено.");
                    System.exit(0);
                    break;

                default:

                    System.out.println("Неизвестная команда.");
                    break;
            }
        }
    }

    private static RepairOrder createOrder(int id) {

        Car car = new Car(
                id,
                "Toyota",
                "Camry"
        );

        Customer customer = new Customer(
                id,
                "Иван Иванов"
        );

        return new RepairOrder(
                id,
                car,
                customer
        );
    }
}