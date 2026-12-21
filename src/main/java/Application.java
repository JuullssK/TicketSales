import java.util.List;
import config.ApplicationConfig;
import model.Customer;
import model.Event;
import model.Ticket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import repository.InMemoryTicketRepository;
import service.OrderService;

public final class Application {
    private static final Logger LOGGER = LoggerFactory.getLogger(Application.class);

    private Application() {
    }

    public static void main(String[] args) {
        try {
            ApplicationConfig config = ApplicationConfig.load();
            LOGGER.info("Настройки загружены. Окружение={}, доступно билетов={}, лимит заказа={}",
                    config.environment(), config.availableTickets(), config.maxTicketsPerOrder());
            String key = System.getenv("CANCEL_ORDER_TOKEN");
            OrderService service = new OrderService(new InMemoryTicketRepository(),
                    config.maxTicketsPerOrder(), key);
            Event event = new Event(1L, "Учебный концерт", config.availableTickets());
            Customer customer = new Customer(1L, "Учебный покупатель");
            List<Ticket> lastOrder = null;
            for (int quantity : new int[] {3, 2, 2}) {
                try {
                    lastOrder = service.buy(event, customer, quantity);
                    LOGGER.info("Покупка {} билетов выполнена. Осталось мест={}", quantity, event.getAvailableSeats());
                } catch (IllegalArgumentException | IllegalStateException exception) {
                    LOGGER.info("Покупка {} билетов отклонена. Причина — {}. Осталось мест={}",
                            quantity, exception.getMessage(), event.getAvailableSeats());
                }
            }
            if (lastOrder != null && key != null && !key.isBlank()) {
                service.cancel(lastOrder, key);
                LOGGER.info("Административная отмена выполнена. Осталось мест={}", event.getAvailableSeats());
            } else {
                LOGGER.info("Отмена пропущена — нужен активный заказ и тестовый ключ");
            }
        } catch (Exception exception) {
            LOGGER.error("Ошибка настроек или выполнения программы — {}", exception.getMessage());
            System.exit(1);
        }
    }
}
