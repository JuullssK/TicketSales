package app;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import model.Customer;
import model.Event;
import repository.InMemoryTicketRepository;
import service.TicketService;

public final class MonitoringDemo {

    private static final int METRICS_PORT = 8081;
    private static final int AVAILABLE_SEATS = 2;

    private MonitoringDemo() {
    }

    public static void main(String[] args) throws IOException {
        PrometheusMeterRegistry registry =
                new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);

        try {
            TicketService service = new TicketService(
                    new InMemoryTicketRepository(), registry);

            HttpServer server = HttpServer.create(
                    new InetSocketAddress("127.0.0.1", METRICS_PORT), 0);
            server.createContext("/metrics", exchange -> sendMetrics(exchange, registry));
            server.start();

            try {
                System.out.println("Метрики доступны по адресу http://127.0.0.1:8081/metrics");
                System.out.println("Доступно мест — " + AVAILABLE_SEATS);
                System.out.println("Команды — buy (купить билет), exit (выйти).");
                runPurchases(service);
            } finally {
                server.stop(0);
            }
        } finally {
            registry.close();
        }
    }

    private static void runPurchases(TicketService service) {
        Event event = new Event(1L, "Учебный концерт", AVAILABLE_SEATS);
        Customer customer = new Customer(1L, "Учебный покупатель");
        long nextTicketId = 1L;

        try (Scanner scanner = new Scanner(System.in)) {
            while (scanner.hasNextLine()) {
                String command = scanner.nextLine().trim();

                if ("exit".equalsIgnoreCase(command)) {
                    return;
                }

                if (!"buy".equalsIgnoreCase(command)) {
                    System.out.println("Введите buy для покупки или exit для выхода.");
                    continue;
                }

                try {
                    service.buyTicket(nextTicketId, event, customer);
                    System.out.println("Билет куплен. Номер билета — " + nextTicketId);
                    nextTicketId++;
                } catch (IllegalStateException exception) {
                    System.out.println("Ошибка. " + exception.getMessage());
                }
            }
        }
    }

    private static void sendMetrics(HttpExchange exchange, PrometheusMeterRegistry registry)
            throws IOException {
        byte[] response = registry.scrape().getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
                "Content-Type", "text/plain; version=0.0.4; charset=utf-8");
        exchange.sendResponseHeaders(200, response.length);

        try (OutputStream body = exchange.getResponseBody()) {
            body.write(response);
        }
    }
}