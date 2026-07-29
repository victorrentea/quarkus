package victor.training.quarkus.d_chain.offers;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import victor.training.quarkus.d_chain.Cart;
import victor.training.quarkus.d_chain.OfferProcessor;

/**
 * PASUL 4 (ULTIMUL): "peste 300 lei, transport gratuit" — calculat pe ce plateste REAL clientul,
 * deci trebuie sa ruleze dupa toate reducerile. Spring: @Order(4).
 */
@Priority(10)
@ApplicationScoped
public class FreeShippingProcessor implements OfferProcessor {
  private static final double THRESHOLD = 300;

  @Override
  public void apply(Cart cart) {
    double payable = cart.total() - cart.shippingCost();
    if (payable >= THRESHOLD) {
      cart.makeShippingFree();
      cart.logOffer("TRANSPORT GRATUIT (peste " + THRESHOLD + " lei)");
    }
  }
}
