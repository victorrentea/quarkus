package victor.training.quarkus.d_chain;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ZIUA 2, lectia durabila din exercitiul EMAG: <b>daca ordinea conteaza, testeaz-o</b>.
 * <p>
 * Testul asta e cel care te salveaza la migrarea Spring → Quarkus, unde {@code @Order} crescator
 * devine {@code @Priority} descrescator.
 */
@QuarkusTest
class OfferGatewayTest {

  @Inject
  OfferGateway gateway;

  @Test
  void ordineaProcesatorilorEsteCeaAsteptata() {
    Cart cart = new Cart(new CartItem("Laptop", Category.ELECTRONICS, 100, 3))
        .withVoucher("EMAG50");

    gateway.applyOffers(cart);

    // bulk (-10% din 300 = 30) → electro (-15% din 270 = 40.5) → voucher (-50) → transport
    assertThat(cart.appliedOffers()).containsExactly(
        "BULK -10% Laptop",
        "ZILELE ELECTRO -15% pe Laptop",
        "VOUCHER EMAG50 -50.0 lei");
    assertThat(cart.itemsTotal()).isEqualTo(229.5);
    assertThat(cart.total()).isEqualTo(229.5 - 50 + Cart.STANDARD_SHIPPING);
  }

  @Test
  void transportGratuitPesteTreiSute() {
    Cart cart = new Cart(new CartItem("TV", Category.FASHION, 200, 2));

    gateway.applyOffers(cart);

    assertThat(cart.shippingCost()).isZero();
    assertThat(cart.appliedOffers()).contains("TRANSPORT GRATUIT (peste 300.0 lei)");
  }

  /**
   * ⚠️ Nu citi {@code gateway.processors} direct din test: primesti null, pentru ca {@code gateway}
   * e un {@code _ClientProxy} si doar apelurile de metoda ajung la instanta reala.
   * <p>
   * ⭐ Si observa ordinea: @Priority DESCRESCATOR. Daca ai copiat @Order(1..4) din Spring
   * in @Priority(1..4), lista de mai jos iese fix invers si testul asta te prinde.
   */
  @Test
  void ordineaDinLista() {
    List<String> names = gateway.processorNames();

    assertThat(names).hasSize(4);
    assertThat(names.get(0)).startsWith("BulkDiscountProcessor");
    assertThat(names.get(3)).startsWith("FreeShippingProcessor");
  }
}
