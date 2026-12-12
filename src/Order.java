import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Order implements Billable {
    private static final double TAX_RATE = 0.05;
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final int orderId;
    private final String customerName;
    private final List<OrderItem> items;
    private OrderStatus status;
    private final PaymentMethod paymentMethod;
    private final double discountPercent;
    private final boolean rushOrder;
    private final LocalDateTime createdAt;

    public Order(int orderId, String customerName, double discountPercent,
                 PaymentMethod paymentMethod, boolean rushOrder) {
        this(orderId, customerName, discountPercent, paymentMethod, rushOrder,
                LocalDateTime.now(), OrderStatus.PENDING);
    }

    public Order(int orderId, String customerName, double discountPercent,
                 PaymentMethod paymentMethod, boolean rushOrder,
                 LocalDateTime createdAt, OrderStatus status) {
        this.orderId = orderId;
        this.customerName = customerName;
        this.discountPercent = discountPercent;
        this.paymentMethod = paymentMethod;
        this.rushOrder = rushOrder;
        this.createdAt = createdAt;
        this.status = status;
        this.items = new ArrayList<>();
    }

    public int getOrderId() {
        return orderId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public double getDiscountPercent() {
        return discountPercent;
    }

    public boolean isRushOrder() {
        return rushOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public void addItem(MenuItem menuItem, int quantity) {
        for (OrderItem existing : items) {
            if (existing.getItem().getId() == menuItem.getId()) {
                existing.addQuantity(quantity);
                return;
            }
        }
        items.add(new OrderItem(menuItem, quantity));
    }

    @Override
    public double calculateSubtotal() {
        double subtotal = 0.0;
        for (OrderItem item : items) {
            subtotal += item.getLineTotal();
        }
        return subtotal;
    }

    public double getDiscountAmount() {
        return calculateSubtotal() * (discountPercent / 100.0);
    }

    @Override
    public double calculateTax() {
        double taxableAmount = calculateSubtotal() - getDiscountAmount();
        return taxableAmount * TAX_RATE;
    }

    @Override
    public double calculateTotal() {
        double taxableAmount = calculateSubtotal() - getDiscountAmount();
        return taxableAmount + calculateTax();
    }

    public int getEstimatedPrepTime() {
        int maxPrep = 0;
        for (OrderItem item : items) {
            if (item.getItem().getPrepTimeMinutes() > maxPrep) {
                maxPrep = item.getItem().getPrepTimeMinutes();
            }
        }
        return maxPrep;
    }

    public String formatReceipt() {
        String rushTag = rushOrder ? " [RUSH]" : "";
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Order #%d%s | Customer: %s | %s | Paid: %s | %s%n",
                orderId, rushTag, customerName, status, paymentMethod, createdAt.format(TIME_FORMAT)));
        for (OrderItem item : items) {
            sb.append("  - ").append(item).append(System.lineSeparator());
        }
        sb.append(String.format("  Subtotal: Rs. %.2f | Discount (%.0f%%): -Rs. %.2f | Tax (5%%): Rs. %.2f | Total: Rs. %.2f%n",
                calculateSubtotal(), discountPercent, getDiscountAmount(), calculateTax(), calculateTotal()));
        return sb.toString();
    }
}
