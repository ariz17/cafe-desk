public abstract class MenuItem {
    private final int id;
    private final String name;
    private final double price;
    private final int prepTimeMinutes;

    public MenuItem(int id, String name, double price, int prepTimeMinutes) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public double getPrice() {
        return price;
    }

    public int getPrepTimeMinutes() {
        return prepTimeMinutes;
    }

    public abstract String getCategory();

    public abstract String getPreparationNote();

    @Override
    public String toString() {
        return String.format("[%d] %-16s | %-11s | Rs. %6.2f | %2d min",
                id, name, getCategory(), price, prepTimeMinutes);
    }
}
