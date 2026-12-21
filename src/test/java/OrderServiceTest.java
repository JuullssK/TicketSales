import static org.junit.jupiter.api.Assertions.*;
import model.Customer;
import model.Event;
import model.Ticket;
import repository.InMemoryTicketRepository;
import service.OrderService;
import org.junit.jupiter.api.Test;

class OrderServiceTest {
    @Test
    void limitsAndCancellation() {
        var repository = new InMemoryTicketRepository();
        var service = new OrderService(repository, 2, "fictional-unit-test-key");
        var event = new Event(1L, "Concert", 3);
        var customer = new Customer(1L, "Customer");
        assertThrows(IllegalArgumentException.class, () -> service.buy(event, customer, 3));
        assertThrows(IllegalArgumentException.class, () -> service.buy(event, customer, 0));
        assertEquals(3, event.getAvailableSeats());
        var order = service.buy(event, customer, 2);
        assertEquals(2, repository.findAll().size());
        assertThrows(IllegalStateException.class, () -> service.buy(event, customer, 2));
        assertEquals(1, event.getAvailableSeats());
        assertThrows(SecurityException.class, () -> service.cancel(order, "wrong"));
        assertThrows(SecurityException.class, () -> service.cancel(order, null));
        assertEquals(1, event.getAvailableSeats());
        service.cancel(order, "fictional-unit-test-key");
        assertEquals(3, event.getAvailableSeats());
        assertTrue(repository.findAll().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> service.cancel(order, "fictional-unit-test-key"));
        assertEquals(3, event.getAvailableSeats());
    }

    @Test
    void missingCredentialDeniesCancellation() {
        var service = new OrderService(new InMemoryTicketRepository(), 4, null);
        var order = service.buy(new Event(1L, "Concert", 6), new Customer(1L, "Customer"), 3);
        assertThrows(SecurityException.class, () -> service.cancel(order, "anything"));
    }

    @Test
    void failedOrderRestoresAlreadyPurchasedSeats() {
        var repository = new InMemoryTicketRepository() {
            private int saves;
            @Override
            public void save(Ticket ticket) {
                saves++;
                if (saves == 2) {
                    throw new IllegalStateException("Storage failure");
                }
                super.save(ticket);
            }
        };
        var service = new OrderService(repository, 4, null);
        var event = new Event(1L, "Concert", 6);
        assertThrows(IllegalStateException.class,
                () -> service.buy(event, new Customer(1L, "Customer"), 3));
        assertEquals(6, event.getAvailableSeats());
        assertTrue(repository.findAll().isEmpty());
    }
}
