public class OrderItem {
    private final MenuItem item;
    private int quantity;

    public OrderItem(MenuItem item, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero.");
        }
        this.item = item;
        this.quantity = quantity;
    }

    public MenuItem getItem() {
        return item;
    }

    public int getQuantity() {
        return quantity;
    }

    public void addQuantity(int extra) {
        if (extra > 0) {
            this.quantity += extra;
        }
    }

    public double getLineTotal() {
        return item.getPrice() * quantity;
    }

    @Override
    public String toString() {
        return String.format("%-16s x%-2d = Rs. %7.2f (%s)",
                item.getName(), quantity, getLineTotal(), item.getPreparationNote());
    }
}
