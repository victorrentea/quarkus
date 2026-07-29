package victor.training.quarkus.d_chain;

/** Toate ofertele implementeaza asta; CDI le gaseste pe toate si mi le injecteaza ca List. */
public interface OfferProcessor {
  void apply(Cart cart);
}
