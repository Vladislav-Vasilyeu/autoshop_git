package by.ipprpo.autoshop_maven.monitoring;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class MetricsServer {

    private MetricsServer() {
    }

    public static void start() throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8081), 0
        );

        server.createContext("/metrics", exchange -> {

            String response =
                    ApplicationMetrics.getRegistry().scrape();

            byte[] bytes =
                    response.getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8"
            );

            exchange.sendResponseHeaders(200, bytes.length);

            try (OutputStream output = exchange.getResponseBody()) {
                output.write(bytes);
            }
        });

        server.start();

        System.out.println(
                "Metrics server started: http://localhost:8081/metrics"
        );
    }
}