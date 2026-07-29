package victor.training.quarkus.d_chain;

public class CartItem {
  private final String product;
  private final Category category;
  private final double unitPrice;
  private final int quantity;
  private double lineDiscount;

  public CartItem(String product, Category category, double unitPrice, int quantity) {
    this.product = product;
    this.category = category;
    this.unitPrice = unitPrice;
    this.quantity = quantity;
  }

  public String product() { return product; }
  public Category category() { return category; }
  public int quantity() { return quantity; }

  /** Valoarea liniei INAINTE de orice reducere. */
  public double grossValue() { return unitPrice * quantity; }

  /** Valoarea liniei DUPA reducerile aplicate pe linie. */
  public double lineTotal() { return Math.max(0, grossValue() - lineDiscount); }

  public void addLineDiscount(double amount) { lineDiscount += amount; }
}
