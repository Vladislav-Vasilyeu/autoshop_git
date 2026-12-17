package by.ipprpo.autoshop_maven.monitoring;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MetricsEndpointTest {
    @Test void exposesLivePrometheusCountersAndRestrictsDemoMethod() throws Exception {
        try (ApplicationMetrics metrics = new ApplicationMetrics();
             MetricsServer server = new MetricsServer(metrics, 0, () -> metrics.operations.increment())) {
            var client = HttpClient.newHttpClient();
            String base = "http://127.0.0.1:" + server.port();
            var initial = client.send(HttpRequest.newBuilder(URI.create(base + "/metrics")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, initial.statusCode());
            assertTrue(initial.body().contains("application_operations_total 0.0"));
            var denied = client.send(HttpRequest.newBuilder(URI.create(base + "/demo")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(405, denied.statusCode());
            client.send(HttpRequest.newBuilder(URI.create(base + "/demo")).POST(HttpRequest.BodyPublishers.noBody()).build(),
                    HttpResponse.BodyHandlers.ofString());
            var changed = client.send(HttpRequest.newBuilder(URI.create(base + "/metrics")).build(),
                    HttpResponse.BodyHandlers.ofString());
            assertTrue(changed.body().contains("application_operations_total 1.0"));
        }
    }
}
