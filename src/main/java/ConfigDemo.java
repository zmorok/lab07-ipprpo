import config.ApplicationConfig;
import model.Customer;
import model.Dish;
import model.Order;
import repository.OrderRepository;
import service.OrderService;

import java.util.List;

public class ConfigDemo {
    public static void main(String[] args) {
        ApplicationConfig config;
        try {
            config = ApplicationConfig.load();
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка конфигурации: " + e.getMessage());
            System.exit(1);
            return;
        }

        System.out.printf("Конфигурация: env=%s, minOrder=%.2f, delivery=%.2f, discount=%.1f%%, secretSet=%s%n",
                config.getEnvironment(), config.getMinOrderAmount(),
                config.getDeliveryCost(), config.getAdminPromoDiscount(), config.hasAdminPromoSecret());

        OrderService orderService = new OrderService(new OrderRepository(), config);
        Customer customer = new Customer(1, "Иванов", "Иван", "Иванович", "123", 2000.0);
        Dish salad = new Dish(1, "Салат", new String[]{}, 200.0);
        Dish steak = new Dish(2, "Стейк", new String[]{}, 500.0);
        Dish shrimp = new Dish(3, "Креветка", new String[]{}, 50.0);

        tryOrder(orderService, customer, salad, "1) Салат 200.0");
        Order steakOrder = tryOrder(orderService, customer, steak, "2) Стейк 500.0");
        tryOrder(orderService, customer, shrimp, "3) Креветка 50.0");

        if (steakOrder != null) {
            tryPromo(orderService, steakOrder, customer, "wrong-key");
            tryPromo(orderService, steakOrder, customer, config.getAdminPromoSecret());
        }
    }

    private static Order tryOrder(OrderService service, Customer customer, Dish dish, String label) {
        try {
            Order order = service.createOrder(customer, List.of(dish));
            System.out.printf("%s -> оформлен №%d (блюда=%.2f, доставка=%.2f, итого=%.2f)%n",
                    label, order.id, order.dishesPrice, order.deliveryCost, order.price);
            return order;
        } catch (IllegalArgumentException e) {
            System.out.println(label + " -> отказ: " + e.getMessage());
            return null;
        }
    }

    private static void tryPromo(OrderService service, Order order, Customer customer, String secret) {
        try {
            double before = order.price;
            service.applyAdminPromoCode(order, customer, "ADMIN-VIP", secret);
            System.out.printf("4) Промокод '%s' применен: до=%.2f, после=%.2f%n",
                    order.promoCode, before, order.price);
        } catch (SecurityException e) {
            System.out.println("4) Промокод отклонен: " + e.getMessage());
        }
    }
}
