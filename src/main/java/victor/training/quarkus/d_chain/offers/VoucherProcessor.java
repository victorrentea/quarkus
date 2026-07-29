package victor.training.quarkus.d_chain.offers;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import victor.training.quarkus.d_chain.Cart;
import victor.training.quarkus.d_chain.OfferProcessor;

import java.util.Map;

/**
 * PASUL 3: voucher cadou, scazut din totalul comenzii. DUPA reducerile pe linii,
 * INAINTE de transport (poate sa te scoata din pragul de transport gratuit). Spring: @Order(3).
 */
@Priority(20)
@ApplicationScoped
public class VoucherProcessor implements OfferProcessor {
  private static final Map<String, Double> VOUCHERS = Map.of(
      "EMAG50", 50.0,
      "BLACKFRIDAY100", 100.0);

  @Override
  public void apply(Cart cart) {
    if (cart.voucherCode() == null) {
      return; // Map.of(..).get(null) arunca NPE
    }
    Double value = VOUCHERS.get(cart.voucherCode());
    if (value != null) {
      cart.addOrderDiscount(value);
      cart.logOffer("VOUCHER " + cart.voucherCode() + " -" + value + " lei");
    }
  }
}
