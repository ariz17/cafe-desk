import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CsvStorage {
    private final Path menuPath;
    private final Path ordersPath;

    public CsvStorage(String dataDir) {
        Path base = Paths.get(dataDir);
        this.menuPath = base.resolve("menu.csv");
        this.ordersPath = base.resolve("orders.csv");
    }

    public Map<Integer, MenuItem> loadMenu() throws IOException {
        Map<Integer, MenuItem> menu = new LinkedHashMap<>();
        if (!Files.exists(menuPath)) {
            return menu;
        }

        try (BufferedReader reader = Files.newBufferedReader(menuPath)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 6) {
                    continue;
                }
                int id = Integer.parseInt(parts[0].trim());
                String type = parts[1].trim().toUpperCase();
                String name = parts[2].trim();
                double price = Double.parseDouble(parts[3].trim());
                int prepMin = Integer.parseInt(parts[4].trim());
                boolean flag = Boolean.parseBoolean(parts[5].trim());

                MenuItem item = "BEVERAGE".equals(type)
                        ? new BeverageItem(id, name, price, prepMin, flag)
                        : new FoodItem(id, name, price, prepMin, flag);
                menu.put(id, item);
            }
        }
        return menu;
    }

    public List<Order> loadOrders(Map<Integer, MenuItem> menu) throws IOException {
        List<Order> loaded = new ArrayList<>();
        if (!Files.exists(ordersPath)) {
            return loaded;
        }

        try (BufferedReader reader = Files.newBufferedReader(ordersPath)) {
            String line = reader.readLine(); // skip header
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length < 8) {
                    continue;
                }
                int orderId = Integer.parseInt(parts[0].trim());
                String customerName = parts[1].trim();
                OrderStatus status = OrderStatus.valueOf(parts[2].trim());
                PaymentMethod paymentMethod = PaymentMethod.valueOf(parts[3].trim());
                double discountPct = Double.parseDouble(parts[4].trim());
                boolean rush = Boolean.parseBoolean(parts[5].trim());
                LocalDateTime createdAt = LocalDateTime.parse(parts[6].trim());
                String encodedItems = parts[7].trim();

                Order order = new Order(orderId, customerName, discountPct, paymentMethod, rush, createdAt, status);
                for (String token : encodedItems.split(";")) {
                    if (token.trim().isEmpty()) {
                        continue;
                    }
                    String[] pair = token.split(":");
                    if (pair.length == 2) {
                        int itemId = Integer.parseInt(pair[0].trim());
                        int qty = Integer.parseInt(pair[1].trim());
                        MenuItem menuItem = menu.get(itemId);
                        if (menuItem != null && qty > 0) {
                            order.addItem(menuItem, qty);
                        }
                    }
                }
                if (!order.getItems().isEmpty()) {
                    loaded.add(order);
                }
            }
        }
        return loaded;
    }

    public void saveOrders(List<Order> orders) throws IOException {
        Path parent = ordersPath.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }

        try (BufferedWriter writer = Files.newBufferedWriter(ordersPath)) {
            writer.write("order_id,customer_name,status,payment_method,discount_pct,rush,created_at,items");
            writer.newLine();
            for (Order order : orders) {
                String safeName = order.getCustomerName().replace(",", " ");
                StringBuilder itemsEncoded = new StringBuilder();
                List<OrderItem> items = order.getItems();
                for (int i = 0; i < items.size(); i++) {
                    OrderItem oi = items.get(i);
                    if (i > 0) {
                        itemsEncoded.append(";");
                    }
                    itemsEncoded.append(oi.getItem().getId()).append(":").append(oi.getQuantity());
                }
                writer.write(String.format("%d,%s,%s,%s,%.2f,%b,%s,%s",
                        order.getOrderId(),
                        safeName,
                        order.getStatus().name(),
                        order.getPaymentMethod().name(),
                        order.getDiscountPercent(),
                        order.isRushOrder(),
                        order.getCreatedAt().toString(),
                        itemsEncoded.toString()));
                writer.newLine();
            }
        }
    }
}
