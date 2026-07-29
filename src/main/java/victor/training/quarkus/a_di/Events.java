package victor.training.quarkus.a_di;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.ObservesAsync;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.jboss.logging.Logger;

/**
 * ZIUA 1: evenimente proprii ale aplicatiei.
 *
 * <pre>
 *   Spring                                        | Quarkus (CDI standard)
 *   ----------------------------------------------|------------------------------------------------
 *   @Inject ApplicationEventPublisher publisher   | @Inject Event&lt;OrderPlaced&gt; event
 *   publisher.publishEvent(new OrderPlaced(...))  | event.fire(new OrderPlaced(...))
 *   @EventListener void on(OrderPlaced e)         | void on(@Observes OrderPlaced e)
 *   @Order(1) pe listener                         | @Priority(1) pe parametrul @Observes
 *   @Async + @EventListener                       | event.fireAsync(...) + @ObservesAsync ⭐
 *   @TransactionalEventListener(AFTER_COMMIT)     | @Observes(during = AFTER_SUCCESS) ⭐
 *   (nu are echivalent)                           | qualifiers pe eveniment: event.select(...) ⭐
 * </pre>
 *
 * <h3>Ce e la fel (deci capcanele din Spring raman)</h3>
 * <ul>
 *   <li>{@code fire()} e <b>sincron</b>: acelasi thread, aceeasi tranzactie, apelantul asteapta</li>
 *   <li>o exceptie dintr-un observer <b>iese</b> la cel care a aruncat evenimentul si opreste restul</li>
 *   <li>daca nu exista niciun observer, evenimentul se pierde in tacere</li>
 * </ul>
 *
 * <h3>⭐ Ce ai in plus fata de Spring</h3>
 * <ul>
 *   <li><b>Qualifiers pe evenimente</b>: acelasi TIP de eveniment, ascultatori diferiti, selectati
 *       prin adnotare — nu prin {@code if} in listener.</li>
 *   <li><b>{@code fireAsync}</b> intoarce un {@code CompletionStage} in care ADUNA exceptiile
 *       observerilor. In Spring, {@code @Async @EventListener} le inghite complet
 *       ("cea mai periculoasa adnotare", din ziua 2) — aici macar poti sa te uiti la ele.</li>
 *   <li><b>Faze de tranzactie standard</b> (vezi {@code f_tx/Propagation#onOrderPlaced}).</li>
 * </ul>
 *
 * ⚠️ Ordinea observerilor: {@code @Priority} MIC = ruleaza PRIMUL — deci ca {@code @Order} din Spring.
 * <b>Invers fata de {@code @All List<T>}</b> din {@code d_chain/OfferGateway}, unde mare = primul.
 * Da, in acelasi framework, doua conventii opuse. (Verificat ruland: vezi log-ul de la /di/events.)
 */
@Path("/di/events")
@ApplicationScoped
public class Events {
  private static final Logger log = Logger.getLogger(Events.class);

  public record OrderPlaced(String orderId) {
  }

  /** Spring: {@code @Inject ApplicationEventPublisher}. */
  @Inject
  Event<OrderPlaced> orderPlacedEvent;

  @GET
  public String placeOrder() {
    log.info("--- inainte de fire() ---");
    orderPlacedEvent.fire(new OrderPlaced("ORD-1"));   // SINCRON: se intoarce dupa toti observerii
    log.info("--- dupa fire(), acum fireAsync() ---");
    orderPlacedEvent.fireAsync(new OrderPlaced("ORD-2"));
    log.info("--- dupa fireAsync(): NU am asteptat ---");
    return "vezi log-ul: ordinea observerilor si pe ce thread ruleaza fiecare";
  }
}

@ApplicationScoped
class InventoryListener {
  private static final Logger log = Logger.getLogger(InventoryListener.class);

  /** Spring: {@code @Order(1) @EventListener}. Prioritate MICA ⇒ ruleaza PRIMUL. */
  void reserveStock(@Observes @Priority(1) Events.OrderPlaced e) {
    log.infof("1️⃣ InventoryListener: rezerv stocul pentru %s  [thread: %s]",
        e.orderId(), Thread.currentThread().getName());
  }
}

@ApplicationScoped
class InvoiceListener {
  private static final Logger log = Logger.getLogger(InvoiceListener.class);

  void issueInvoice(@Observes @Priority(2) Events.OrderPlaced e) {
    log.infof("2️⃣ InvoiceListener: emit factura pentru %s  [thread: %s]",
        e.orderId(), Thread.currentThread().getName());
  }
}

@ApplicationScoped
class NotificationListener {
  private static final Logger log = Logger.getLogger(NotificationListener.class);

  /**
   * ⭐ {@code @ObservesAsync} prinde DOAR ce a fost trimis cu {@code fireAsync()},
   * si ruleaza pe alt thread. Un observer sincron nu vede evenimentele async, si invers.
   */
  void notifyCustomer(@ObservesAsync Events.OrderPlaced e) {
    log.infof("📧 NotificationListener (ASYNC): trimit mail pentru %s  [thread: %s]",
        e.orderId(), Thread.currentThread().getName());
  }
}
