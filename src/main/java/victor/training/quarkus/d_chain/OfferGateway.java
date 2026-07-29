package victor.training.quarkus.d_chain;

import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

import java.util.List;

/**
 * ZIUA 2 (exercitiul EMAG): "chain of responsibility" prin injectarea tuturor implementarilor.
 *
 * <h3>Spring</h3>
 * <pre>
 *   @Service @RequiredArgsConstructor
 *   class OfferGateway {
 *     private final List&lt;OfferProcessor&gt; processors;   // Spring umple lista singur
 *   }
 *   // ordinea: @Order(1) ruleaza PRIMUL (crescator)
 * </pre>
 *
 * <h3>Quarkus</h3>
 * <pre>
 *   @All List&lt;OfferProcessor&gt; processors;             // ⚠️ FARA @All primesti eroare de build:
 *                                                     // "Unsatisfied dependency for type List&lt;OfferProcessor&gt;"
 *   // ordinea: @Priority(10) ruleaza PRIMUL (DESCRESCATOR!)
 * </pre>
 *
 * <h3>⚠️ Capcana care te prinde garantat la migrare</h3>
 * <b>Ordinea e INVERSATA.</b> In Spring, {@code @Order} mai mic = mai devreme.
 * In Quarkus, {@code @Priority} mai MARE = mai devreme.
 * Daca copiezi mecanic {@code @Order(1..4)} in {@code @Priority(1..4)}, lantul ruleaza EXACT INVERS
 * si — ca in exercitiul de ieri — transportul gratuit se calculeaza inaintea reducerilor.
 * De aceea aici avem 40/30/20/10 in loc de 1/2/3/4.
 * <p>
 * Lectia durabila e aceeasi ca ieri: <b>daca ordinea conteaza, fixeaz-o explicit si testeaz-o</b>
 * (vezi OfferGatewayTest) — nu te baza pe ordinea in care containerul iti umple lista.
 * <p>
 * Alternative in Quarkus, daca vrei control total:
 * <ul>
 *   <li>{@code @Any Instance<OfferProcessor>} + sortare cu comparatorul tau (nu depinzi de @Priority)</li>
 *   <li>{@code @All List<InstanceHandle<OfferProcessor>>} — daca vrei si metadatele bean-ului
 *       (prioritate, clasa, qualifiers) fara sa instantiezi tot</li>
 * </ul>
 */
@ApplicationScoped
public class OfferGateway {
  private static final Logger log = Logger.getLogger(OfferGateway.class);

  @All
  List<OfferProcessor> processors;

  public Cart applyOffers(Cart cart) {
    log.infof("Lantul de procesatori, in ordinea data de @Priority (desc): %s", processorNames());
    for (OfferProcessor processor : processors) {
      processor.apply(cart);
    }
    return cart;
  }

  /**
   * ⚠️ CAPCANA, verificata in {@code OfferGatewayTest}: daca dintr-un test (sau din alt bean)
   * citesti DIRECT campul {@code gateway.processors}, primesti <b>null</b>.
   * Motivul: ce ti s-a injectat e {@code OfferGateway_ClientProxy}, iar campurile lui sunt goale —
   * doar apelurile de METODA sunt delegate catre instanta reala.
   * <p>
   * (In Spring proxy-ul CGLIB are exact aceeasi problema; se vede mai rar pentru ca in teste
   * injectezi de obicei instanta reala.)
   * ⇒ Regula: expune o metoda, nu campul.
   */
  public List<String> processorNames() {
    return processors.stream().map(p -> p.getClass().getSimpleName()).toList();
  }
}
