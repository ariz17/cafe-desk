public class FoodItem extends MenuItem {
    private final boolean vegetarian;

    public FoodItem(int id, String name, double price, int prepTimeMinutes, boolean vegetarian) {
        super(id, name, price, prepTimeMinutes);
        this.vegetarian = vegetarian;
    }

    public boolean isVegetarian() {
        return vegetarian;
    }

    @Override
    public String getCategory() {
        return vegetarian ? "Veg Food" : "Non-Veg Food";
    }

    @Override
    public String getPreparationNote() {
        return vegetarian ? "Prepare on veg counter" : "Prepare on main grill/kitchen";
    }
}
