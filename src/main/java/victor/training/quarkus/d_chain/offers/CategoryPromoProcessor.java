package victor.training.quarkus.d_chain.offers;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import victor.training.quarkus.d_chain.Cart;
import victor.training.quarkus.d_chain.CartItem;
import victor.training.quarkus.d_chain.Category;
import victor.training.quarkus.d_chain.OfferProcessor;

/** PASUL 2: "Zilele Electro: -15% la ELECTRONICS", pe ce a mai ramas din linie. Spring: @Order(2). */
@Priority(30)
@ApplicationScoped
public class CategoryPromoProcessor implements OfferProcessor {
  private static final Category PROMO_CATEGORY = Category.ELECTRONICS;
  private static final double PERCENT = 0.15;

  @Override
  public void apply(Cart cart) {
    for (CartItem item : cart.items()) {
      if (item.category() == PROMO_CATEGORY) {
        item.addLineDiscount(item.lineTotal() * PERCENT);
        cart.logOffer("ZILELE ELECTRO -15% pe " + item.product());
      }
    }
  }
}
