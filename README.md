# CafeDesk

A console-based cafe billing and prep queue system in Core Java with CSV persistence, priority kitchen queue scheduling, promo discounts, tax calculation, payment method settlement, and report export.

## Structure

- `data/menu.csv` — external menu catalog loaded at startup
- `src/Billable.java` — billing interface (`calculateSubtotal`, `calculateTax`, `calculateTotal`)
- `src/MenuItem.java` — abstract menu item base class
- `src/FoodItem.java` & `src/BeverageItem.java` — food and beverage subclasses
- `src/OrderStatus.java` & `src/PaymentMethod.java` — enums for order lifecycle and payment modes
- `src/OrderItem.java` & `src/Order.java` — order composition, discounts, 5% tax, rush flag, and receipt formatting
- `src/CsvStorage.java` — loads `data/menu.csv` and persists orders in `data/orders.csv`
- `src/InvalidOrderException.java` — custom checked exception for order and persistence validation
- `src/RestaurantService.java` — order management, `PriorityQueue` kitchen queue, payment breakdown, and text report export
- `src/Main.java` — interactive console interface

## Compile and Run

Run from the `cafe-desk` directory so `data/menu.csv` is resolved:

```bash
javac -d out src/*.java
java -cp out Main
```
