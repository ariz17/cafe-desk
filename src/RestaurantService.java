import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.stream.Collectors;

public class RestaurantService {
    private final CsvStorage storage;
    private final Map<Integer, MenuItem> menu = new LinkedHashMap<>();
    private final List<Order> orders = new ArrayList<>();
    private int nextOrderId = 1001;

    public RestaurantService() {
        this("data");
    }

    public RestaurantService(String dataDir) {
        this.storage = new CsvStorage(dataDir);
        loadInitialData();
    }

    private void loadInitialData() {
        try {
            menu.putAll(storage.loadMenu());
        } catch (IOException e) {
            System.out.println("Warning: could not read menu.csv (" + e.getMessage() + ")");
        }

        if (menu.isEmpty()) {
            loadFallbackMenu();
        }

        try {
            orders.addAll(storage.loadOrders(menu));
            for (Order order : orders) {
                if (order.getOrderId() >= nextOrderId) {
                    nextOrderId = order.getOrderId() + 1;
                }
            }
        } catch (IOException e) {
            System.out.println("Warning: could not load saved orders (" + e.getMessage() + ")");
        }
    }

    private void loadFallbackMenu() {
        menu.put(1, new FoodItem(1, "Burger", 160.0, 10, false));
        menu.put(2, new FoodItem(2, "Pizza", 290.0, 15, false));
        menu.put(3, new FoodItem(3, "French Fries", 110.0, 8, true));
        menu.put(10, new BeverageItem(10, "Coffee", 85.0, 5, false));
        menu.put(11, new BeverageItem(11, "Lemonade", 60.0, 4, true));
    }

    public List<MenuItem> getMenuItems() {
        return new ArrayList<>(menu.values());
    }

    public MenuItem findMenuItemById(int id) {
        return menu.get(id);
    }

    public List<MenuItem> searchMenu(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return Collections.emptyList();
        }
        String query = keyword.trim().toLowerCase();
        return menu.values().stream()
                .filter(item -> item.getName().toLowerCase().contains(query)
                        || item.getCategory().toLowerCase().contains(query))
                .collect(Collectors.toList());
    }

    public Order createOrder(String customerName, Map<Integer, Integer> itemQuantities,
                             String promoCode, PaymentMethod paymentMethod, boolean rushOrder)
            throws InvalidOrderException {
        if (customerName == null || customerName.trim().isEmpty()) {
            throw new InvalidOrderException("Customer name cannot be empty.");
        }
        if (itemQuantities == null || itemQuantities.isEmpty()) {
            throw new InvalidOrderException("Order must include at least one menu item.");
        }
        if (paymentMethod == null) {
            throw new InvalidOrderException("Payment method is required.");
        }

        double discount = resolveDiscount(promoCode);
        Order order = new Order(nextOrderId++, customerName.trim(), discount, paymentMethod, rushOrder);

        for (Map.Entry<Integer, Integer> entry : itemQuantities.entrySet()) {
            MenuItem item = menu.get(entry.getKey());
            if (item == null) {
                throw new InvalidOrderException("Invalid menu item ID: " + entry.getKey());
            }
            int qty = entry.getValue();
            if (qty <= 0) {
                throw new InvalidOrderException("Quantity must be positive for " + item.getName());
            }
            order.addItem(item, qty);
        }

        orders.add(order);
        persistOrders();
        return order;
    }

    private double resolveDiscount(String promoCode) throws InvalidOrderException {
        if (promoCode == null || promoCode.trim().isEmpty()) {
            return 0.0;
        }
        String code = promoCode.trim().toUpperCase();
        if ("CAFE10".equals(code)) {
            return 10.0;
        }
        if ("FIRST5".equals(code)) {
            return 5.0;
        }
        throw new InvalidOrderException("Unknown promo code: " + promoCode);
    }

    public void updateOrderStatus(int orderId, OrderStatus newStatus) throws InvalidOrderException {
        Order target = findOrderById(orderId);
        if (target == null) {
            throw new InvalidOrderException("Order #" + orderId + " not found.");
        }
        if (target.getStatus() == OrderStatus.CANCELLED) {
            throw new InvalidOrderException("Cannot update a cancelled order.");
        }
        if (target.getStatus() == OrderStatus.COMPLETED && newStatus != OrderStatus.COMPLETED) {
            throw new InvalidOrderException("Completed orders cannot move back to " + newStatus + ".");
        }
        target.setStatus(newStatus);
        persistOrders();
    }

    private void persistOrders() throws InvalidOrderException {
        try {
            storage.saveOrders(orders);
        } catch (IOException e) {
            throw new InvalidOrderException("Failed to save orders to CSV: " + e.getMessage());
        }
    }

    public Order findOrderById(int orderId) {
        for (Order order : orders) {
            if (order.getOrderId() == orderId) {
                return order;
            }
        }
        return null;
    }

    public List<Order> getAllOrders() {
        return Collections.unmodifiableList(orders);
    }

    public PriorityQueue<Order> getKitchenQueue() {
        Comparator<Order> kitchenComparator = Comparator
                .comparing(Order::isRushOrder, Comparator.reverseOrder())
                .thenComparingInt(Order::getEstimatedPrepTime)
                .thenComparingInt(Order::getOrderId);

        PriorityQueue<Order> queue = new PriorityQueue<>(kitchenComparator);
        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.PENDING || order.getStatus() == OrderStatus.PREPARING) {
                queue.add(order);
            }
        }
        return queue;
    }

    public Map<String, Integer> getDishSalesCount() {
        Map<String, Integer> counts = new HashMap<>();
        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.CANCELLED) {
                continue;
            }
            for (OrderItem item : order.getItems()) {
                String name = item.getItem().getName();
                counts.put(name, counts.getOrDefault(name, 0) + item.getQuantity());
            }
        }
        return counts;
    }

    public Map<PaymentMethod, Double> getRevenueByPaymentMethod() {
        Map<PaymentMethod, Double> breakdown = new EnumMap<>(PaymentMethod.class);
        for (PaymentMethod method : PaymentMethod.values()) {
            breakdown.put(method, 0.0);
        }
        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.COMPLETED) {
                PaymentMethod method = order.getPaymentMethod();
                breakdown.put(method, breakdown.get(method) + order.calculateTotal());
            }
        }
        return breakdown;
    }

    public double getTotalRevenue() {
        double total = 0.0;
        for (Order order : orders) {
            if (order.getStatus() == OrderStatus.COMPLETED) {
                total += order.calculateTotal();
            }
        }
        return total;
    }

    public void exportSalesReport(String filePath) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("=== CafeDesk Sales Report ===");
            writer.newLine();
            writer.write(String.format("Total Orders: %d%n", orders.size()));
            writer.write(String.format("Completed Revenue: Rs. %.2f%n", getTotalRevenue()));
            for (Map.Entry<PaymentMethod, Double> entry : getRevenueByPaymentMethod().entrySet()) {
                writer.write(String.format("  %-4s: Rs. %.2f%n", entry.getKey(), entry.getValue()));
            }
            writer.newLine();

            for (Order order : orders) {
                writer.write(order.formatReceipt());
                writer.newLine();
            }
        }
    }
}
