package service;

import java.util.ArrayList;
import java.util.List;
import model.Customer;
import model.Event;
import model.Ticket;
import repository.TicketRepository;

public final class OrderService {
    private final TicketRepository repository;
    private final TicketService tickets;
    private final int maximum;
    private final String cancellationKey;
    private final List<List<Ticket>> activeOrders = new ArrayList<>();
    private long nextId = 1;

    public OrderService(TicketRepository repository, int maximum, String cancellationKey) {
        if (maximum <= 0) {
            throw new IllegalArgumentException("Лимит заказа должен быть больше нуля");
        }
        this.repository = repository;
        this.tickets = new TicketService(repository);
        this.maximum = maximum;
        this.cancellationKey = cancellationKey;
    }

    public List<Ticket> buy(Event event, Customer customer, int quantity) {
        if (quantity <= 0 || quantity > maximum) {
            throw new IllegalArgumentException("Количество билетов в заказе должно быть от 1 до " + maximum);
        }
        if (quantity > event.getAvailableSeats()) {
            throw new IllegalStateException("Недостаточно свободных билетов");
        }
        List<Ticket> order = new ArrayList<>();
        try {
            for (int i = 0; i < quantity; i++) {
                order.add(tickets.buyTicket(nextId++, event, customer));
            }
        } catch (RuntimeException exception) {
            for (Ticket ticket : order) {
                tickets.cancelTicket(ticket);
            }
            throw exception;
        }
        List<Ticket> result = List.copyOf(order);
        activeOrders.add(result);
        return result;
    }

    public void cancel(List<Ticket> order, String providedKey) {
        if (cancellationKey == null || cancellationKey.isBlank()
                || !cancellationKey.equals(providedKey)) {
            throw new SecurityException("Административная отмена запрещена — неверный или отсутствующий ключ");
        }
        if (order == null || order.isEmpty() || !activeOrders.contains(order)
                || !repository.findAll().containsAll(order)) {
            throw new IllegalArgumentException("Заказ не найден среди активных заказов");
        }
        for (Ticket ticket : order) {
            tickets.cancelTicket(ticket);
        }
        activeOrders.remove(order);
    }
}
