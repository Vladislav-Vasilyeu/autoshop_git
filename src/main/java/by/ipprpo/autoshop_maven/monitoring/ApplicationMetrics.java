package by.ipprpo.autoshop_maven.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public final class ApplicationMetrics {

    private static final PrometheusMeterRegistry registry =
            new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

    public static final Counter operations = Counter
            .builder("application.operations")
            .description("Total number of operations")
            .register(registry);

    public static final Counter successfulOperations = Counter
            .builder("application.operations.success")
            .description("Number of successful operations")
            .register(registry);

    public static final Counter errorOperations = Counter
            .builder("application.operations.error")
            .description("Number of failed operations")
            .register(registry);

    public static final Counter repairOrders = Counter
            .builder("repair.orders")
            .description("Number of created repair orders")
            .register(registry);

    private ApplicationMetrics() {
    }

    public static PrometheusMeterRegistry getRegistry() {
        return registry;
    }
}