package service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import model.Customer;
import model.Event;
import model.Ticket;
import repository.TicketRepository;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

public class TicketService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository repository;

    private final Counter operations;
    private final Counter successfulOperations;
    private final Counter failedOperations;
    private final Counter ticketsSold;
    private final Counter purchasesWithoutSeats;

    public TicketService(TicketRepository repository) {
        this(repository, new SimpleMeterRegistry());
    }

    public TicketService(TicketRepository repository, MeterRegistry registry) {
        this.repository = repository;
        operations = registry.counter("application.operations");
        successfulOperations = registry.counter("application.operations.success");
        failedOperations = registry.counter("application.operations.error");
        ticketsSold = registry.counter("tickets.sold");
        purchasesWithoutSeats = registry.counter("ticket.purchase.no.seats");
    }

    public Ticket buyTicket(Long ticketId, Event event, Customer customer) {
        operations.increment();

        try {
            event.reserveSeat();
        } catch (IllegalStateException exception) {
            failedOperations.increment();
            purchasesWithoutSeats.increment();
            LOGGER.warn("Покупка билета невозможна: нет свободных мест. Событие: {}",
                    event.getName());
            throw exception;
        }

        Ticket ticket;
        try {
            ticket = new Ticket(ticketId, event, customer);
            repository.save(ticket);
        } catch (RuntimeException exception) {
            event.releaseSeat();
            failedOperations.increment();
            LOGGER.error("Ошибка при покупке билета. ID билета: {}", ticketId, exception);
            throw exception;
        }

        successfulOperations.increment();
        ticketsSold.increment();
        LOGGER.info("Билет успешно куплен. ID билета: {}, событие: {}",
                ticketId, event.getName());
        return ticket;
    }

    public void cancelTicket(Ticket ticket) {
        repository.delete(ticket);
        ticket.getEvent().releaseSeat();

        LOGGER.info("Билет возвращён. ID билета: {}", ticket.getId());
    }
}