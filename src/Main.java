import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Scanner;

public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final RestaurantService SERVICE = new RestaurantService();

    public static void main(String[] args) {
        boolean running = true;
        System.out.println("=== CafeDesk ===");
        System.out.println("Loaded " + SERVICE.getMenuItems().size() + " menu items and "
                + SERVICE.getAllOrders().size() + " saved orders.");

        while (running) {
            printMenuOptions();
            int choice = readInt("Choose an option: ");

            switch (choice) {
                case 1:
                    showCatalog();
                    break;
                case 2:
                    handleSearch();
                    break;
                case 3:
                    handleNewOrder();
                    break;
                case 4:
                    handleViewOrders();
                    break;
                case 5:
                    handleUpdateStatus();
                    break;
                case 6:
                    handleKitchenQueue();
                    break;
                case 7:
                    handleSalesSummary();
                    break;
                case 8:
                    handleExportReport();
                    break;
                case 0:
                    running = false;
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid option. Try again.");
            }
        }
        SCANNER.close();
    }

    private static void printMenuOptions() {
        System.out.println();
        System.out.println("1. View Menu");
        System.out.println("2. Search Menu");
        System.out.println("3. Place New Order");
        System.out.println("4. View All Orders");
        System.out.println("5. Update Order Status");
        System.out.println("6. View Kitchen Prep Queue (Priority)");
        System.out.println("7. View Sales & Payment Settlement");
        System.out.println("8. Export Sales Report");
        System.out.println("0. Exit");
    }

    private static void showCatalog() {
        System.out.println("\n--- Cafe Menu ---");
        for (MenuItem item : SERVICE.getMenuItems()) {
            System.out.println(item);
        }
    }

    private static void handleSearch() {
        System.out.print("Enter dish name or category: ");
        String keyword = SCANNER.nextLine();
        List<MenuItem> results = SERVICE.searchMenu(keyword);
        if (results.isEmpty()) {
            System.out.println("No matching items found.");
            return;
        }
        for (MenuItem item : results) {
            System.out.println(item);
        }
    }

    private static void handleNewOrder() {
        System.out.print("Customer name: ");
        String customerName = SCANNER.nextLine();

        showCatalog();
        Map<Integer, Integer> cart = new LinkedHashMap<>();

        while (true) {
            int itemId = readInt("Enter Menu Item ID (0 to finish): ");
            if (itemId == 0) {
                break;
            }
            if (SERVICE.findMenuItemById(itemId) == null) {
                System.out.println("Item ID not found.");
                continue;
            }
            int qty = readInt("Quantity: ");
            cart.put(itemId, cart.getOrDefault(itemId, 0) + qty);
        }

        PaymentMethod paymentMethod = readPaymentMethod();
        System.out.print("Rush order? (y/n): ");
        boolean rushOrder = "y".equalsIgnoreCase(SCANNER.nextLine().trim());

        System.out.print("Promo code (CAFE10 / FIRST5 or Enter to skip): ");
        String promo = SCANNER.nextLine();

        try {
            Order order = SERVICE.createOrder(customerName, cart, promo, paymentMethod, rushOrder);
            System.out.println("\nOrder saved! Estimated prep time: " + order.getEstimatedPrepTime() + " min");
            System.out.print(order.formatReceipt());
        } catch (InvalidOrderException e) {
            System.out.println("Could not place order: " + e.getMessage());
        }
    }

    private static PaymentMethod readPaymentMethod() {
        while (true) {
            System.out.println("Payment: 1. CASH  2. UPI  3. CARD");
            int choice = readInt("Select payment method: ");
            switch (choice) {
                case 1:
                    return PaymentMethod.CASH;
                case 2:
                    return PaymentMethod.UPI;
                case 3:
                    return PaymentMethod.CARD;
                default:
                    System.out.println("Invalid payment option.");
            }
        }
    }

    private static void handleViewOrders() {
        List<Order> orders = SERVICE.getAllOrders();
        if (orders.isEmpty()) {
            System.out.println("No orders placed yet.");
            return;
        }
        for (Order order : orders) {
            System.out.println();
            System.out.print(order.formatReceipt());
        }
    }

    private static void handleUpdateStatus() {
        int orderId = readInt("Enter Order ID: ");
        System.out.println("Statuses: 1. PENDING  2. PREPARING  3. COMPLETED  4. CANCELLED");
        int statusChoice = readInt("Select status: ");

        OrderStatus newStatus;
        switch (statusChoice) {
            case 1:
                newStatus = OrderStatus.PENDING;
                break;
            case 2:
                newStatus = OrderStatus.PREPARING;
                break;
            case 3:
                newStatus = OrderStatus.COMPLETED;
                break;
            case 4:
                newStatus = OrderStatus.CANCELLED;
                break;
            default:
                System.out.println("Invalid status choice.");
                return;
        }

        try {
            SERVICE.updateOrderStatus(orderId, newStatus);
            System.out.println("Order #" + orderId + " updated to " + newStatus);
        } catch (InvalidOrderException e) {
            System.out.println("Update failed: " + e.getMessage());
        }
    }

    private static void handleKitchenQueue() {
        PriorityQueue<Order> queue = SERVICE.getKitchenQueue();
        if (queue.isEmpty()) {
            System.out.println("Kitchen queue is empty.");
            return;
        }
        System.out.println("\n--- Kitchen Prep Queue (Rush + Shortest Prep First) ---");
        int position = 1;
        while (!queue.isEmpty()) {
            Order next = queue.poll();
            String rushTag = next.isRushOrder() ? " [RUSH]" : "";
            System.out.printf("%d. Order #%d%s | %s | %s | Est. %d min%n",
                    position++, next.getOrderId(), rushTag, next.getCustomerName(),
                    next.getStatus(), next.getEstimatedPrepTime());
        }
    }

    private static void handleSalesSummary() {
        System.out.printf("%nCompleted Revenue: Rs. %.2f%n", SERVICE.getTotalRevenue());
        System.out.println("Payment Settlement:");
        for (Map.Entry<PaymentMethod, Double> entry : SERVICE.getRevenueByPaymentMethod().entrySet()) {
            System.out.printf("  %-4s : Rs. %.2f%n", entry.getKey(), entry.getValue());
        }

        Map<String, Integer> dishCounts = SERVICE.getDishSalesCount();
        if (dishCounts.isEmpty()) {
            System.out.println("No active dish sales yet.");
            return;
        }
        System.out.println("Dishes ordered:");
        dishCounts.entrySet().stream()
                .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
                .forEach(entry -> System.out.println("  " + entry.getKey() + ": " + entry.getValue()));
    }

    private static void handleExportReport() {
        try {
            SERVICE.exportSalesReport("sales_report.txt");
            System.out.println("Saved report to sales_report.txt");
        } catch (IOException e) {
            System.out.println("Failed to save report: " + e.getMessage());
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = SCANNER.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }
}
