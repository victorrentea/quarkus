package victor.training.quarkus.d_chain.offers;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import victor.training.quarkus.d_chain.Cart;
import victor.training.quarkus.d_chain.CartItem;
import victor.training.quarkus.d_chain.OfferProcessor;

/**
 * PASUL 1: "iei 3+ bucati din acelasi produs → -10% din PRETUL DE LISTA".
 * Spring: {@code @Order(1)} — cel mai mic ruleaza primul.
 * Quarkus: {@code @Priority(40)} — cel mai mare ruleaza primul.
 */
@Priority(40)
@ApplicationScoped
public class BulkDiscountProcessor implements OfferProcessor {
  private static final int MIN_QUANTITY = 3;
  private static final double PERCENT = 0.10;

  @Override
  public void apply(Cart cart) {
    for (CartItem item : cart.items()) {
      if (item.quantity() >= MIN_QUANTITY) {
        item.addLineDiscount(item.grossValue() * PERCENT);
        cart.logOffer("BULK -10% " + item.product());
      }
    }
  }
}
