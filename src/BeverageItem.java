public class BeverageItem extends MenuItem {
    private final boolean servedCold;

    public BeverageItem(int id, String name, double price, int prepTimeMinutes, boolean servedCold) {
        super(id, name, price, prepTimeMinutes);
        this.servedCold = servedCold;
    }

    public boolean isServedCold() {
        return servedCold;
    }

    @Override
    public String getCategory() {
        return servedCold ? "Cold Drink" : "Hot Drink";
    }

    @Override
    public String getPreparationNote() {
        return servedCold ? "Serve chilled with ice" : "Serve fresh and hot";
    }
}
