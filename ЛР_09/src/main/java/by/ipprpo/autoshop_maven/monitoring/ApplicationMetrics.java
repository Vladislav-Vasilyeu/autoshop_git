package by.ipprpo.autoshop_maven.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Timer;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;

public final class ApplicationMetrics implements AutoCloseable {
    private final PrometheusMeterRegistry registry = new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
    public final Counter operations = registry.counter("application.operations");
    public final Counter successfulOperations = registry.counter("application.operations.success");
    public final Counter errorOperations = registry.counter("application.operations.error");
    public final Counter errors = registry.counter("application.errors");
    public final Counter notificationErrors = registry.counter("notification.errors");
    public final Counter repairOrders = registry.counter("repair.orders");
    public final Timer duration = registry.timer("application.operation.duration");

    public PrometheusMeterRegistry getRegistry() {
        return registry;
    }

    @Override
    public void close() {
        registry.close();
    }
}
