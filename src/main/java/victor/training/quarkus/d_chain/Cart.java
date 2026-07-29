package victor.training.quarkus.d_chain;

import java.util.ArrayList;
import java.util.List;

/** Model identic cu cel din spring-emag — ca sa se vada doar diferenta de <i>wiring</i>. */
public class Cart {
  public static final double STANDARD_SHIPPING = 19.99;

  private final List<CartItem> items = new ArrayList<>();
  private final List<String> appliedOffers = new ArrayList<>();
  private String voucherCode;
  private double orderDiscount;
  private double shippingCost = STANDARD_SHIPPING;

  public Cart(CartItem... items) {
    this.items.addAll(List.of(items));
  }

  public List<CartItem> items() { return items; }

  public Cart withVoucher(String voucherCode) {
    this.voucherCode = voucherCode;
    return this;
  }

  public String voucherCode() { return voucherCode; }

  public double itemsTotal() { return items.stream().mapToDouble(CartItem::lineTotal).sum(); }

  public double total() { return Math.max(0, itemsTotal() - orderDiscount) + shippingCost; }

  public double shippingCost() { return shippingCost; }

  public void addOrderDiscount(double amount) { orderDiscount += amount; }

  public void makeShippingFree() { shippingCost = 0; }

  public List<String> appliedOffers() { return appliedOffers; }

  public void logOffer(String description) { appliedOffers.add(description); }
}
