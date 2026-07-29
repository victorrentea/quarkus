package victor.training.quarkus.f_tx;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.jboss.logging.Logger;

import java.io.IOException;

/**
 * ZIUA 2, miezul zilei: {@code @Transactional} = un thread, o conexiune, un commit.
 *
 * <h3>Ce e IDENTIC</h3>
 * <ul>
 *   <li>tranzactia e legata de <b>thread</b> ⇒ sari pe alt thread si ai iesit din ea, fara avertisment</li>
 *   <li>{@code RuntimeException} care iese prin proxy ⇒ ROLLBACK; <b>checked exception ⇒ COMMIT</b>
 *       (aceeasi mostenire EJB din 2003, aceeasi surpriza)</li>
 *   <li>marcarea <b>rollback-only</b> e la fel de ireversibila: daca o tranzactie interioara
 *       a marcat-o, degeaba prinzi exceptia — commit-ul de la final crapa</li>
 *   <li>write-behind, dirty checking, first level cache — acelasi Hibernate</li>
 * </ul>
 * ⚠️ <b>O exceptie importanta:</b> {@code this.metoda()} adnotata {@code @Transactional}
 * <b>CHIAR deschide tranzactie in Quarkus</b> — spre deosebire de Spring. Motivul e in
 * {@code c_proxy/Maths}: instanta bean-ului e {@code _Subclass}-ul care suprascrie metoda,
 * deci apelul local trece tot prin interceptor. Capcana asta pur si simplu nu exista aici.
 *
 * <h3>Ce DIFERA</h3>
 * <pre>
 *   Spring                                            | Quarkus (JTA / Narayana)
 *   --------------------------------------------------|---------------------------------------------
 *   org.springframework...annotation.Transactional     | jakarta.transaction.Transactional
 *   propagation = Propagation.REQUIRES_NEW             | @Transactional(REQUIRES_NEW)   (Transactional.TxType)
 *   rollbackFor = / noRollbackFor =                    | rollbackOn = / dontRollbackOn =
 *   readOnly = true                                    | ❌ NU EXISTA  (vezi PlayJpa#lazyLoading)
 *   timeout = 30                                       | @TransactionConfiguration(timeout=30) sau QuarkusTransaction
 *   isolation = Isolation.SERIALIZABLE                 | ❌ nu pe adnotare — se seteaza pe datasource
 *   TransactionTemplate                                | QuarkusTransaction.requiringNew().run(...)  ⭐ mai clar
 *   @TransactionalEventListener(AFTER_COMMIT)          | @Observes(during = TransactionPhase.AFTER_SUCCESS) ⭐ standard CDI
 *   TransactionSynchronizationManager.isActualTransactionActive() | QuarkusTransaction.isActive()
 * </pre>
 * ⭐ Un plus real: {@link QuarkusTransaction} — API fluent, fara boilerplate de callback:
 * {@code QuarkusTransaction.requiringNew().timeout(5).run(() -> ...)}. E varianta pe care Victor
 * o recomanda si in Spring ({@code TransactionTemplate}) in loc de {@code REQUIRES_NEW} pe adnotare.
 */
@Path("/tx")
@ApplicationScoped
public class PlayTransactions {
  private static final Logger log = Logger.getLogger(PlayTransactions.class);

  @Inject EntityManager entityManager;   // acelasi EntityManager ca in Spring
  @Inject OtherClass other;

  @GET
  @Path("/play")
  @Transactional
  public String play() throws IOException {
    try {
      new MyEntity("JPA1").persist();
      new MyEntity("JPA2").persist();
      System.out.println(1 / 0); // nu cauzeaza rollback: exceptia e prinsa aici, nu iese prin proxy
    } catch (Throwable e) {
      log.error("Shawarma", e);
    }
    try {
      other.extracted();
    } catch (RuntimeException e) {
      // ⚠️ IDENTIC cu Spring: exceptia a trecut prin interceptorul lui other() si a marcat
      // tranzactia curenta ca rollback-only. Faptul ca o prind aici NU o resuscita.
      log.info("Ignoring: " + e);
    }
    // ⚠️⚠️ DAR: verificat pe /tx/count → inainte 1 rand, dupa tot 1 rand (JPA1/2/3 au disparut),
    //      SI TOTUSI endpointul intoarce 200, fara nicio exceptie.
    //      In Spring, commit-ul unei tranzactii rollback-only arunca UnexpectedRollbackException ⇒ 500.
    //      Aici rollback-ul e TACUT: userul primeste "OK" pentru o operatie care n-a salvat nimic.
    //      ⇒ Daca prinzi exceptii intr-o metoda tranzactionala, verifica explicit:
    //         QuarkusTransaction.isRollbackOnly()  (sau nu le prinde deloc).
    return "vezi /tx/count: cate randuri au ramas?";
  }

  /** Cate randuri sunt in DB — ca sa vezi negru pe alb ce a comis si ce a facut rollback. */
  @GET
  @Path("/count")
  @Transactional
  public String count() {
    return "MyEntity rows = " + MyEntity.count();
  }

  /**
   * Echivalentul lui {@code TransactionTemplate} — cand chiar vrei o tranzactie separata,
   * fara sa muti codul intr-un alt bean doar ca sa treaca printr-un proxy.
   */
  @GET
  @Path("/audit")
  public String auditSurvivesRollback() {
    QuarkusTransaction.requiringNew().run(() ->
        new MyEntity("AUDIT-" + System.nanoTime()).persist());
    return "auditul e comis independent";
  }
}

@ApplicationScoped
class OtherClass {
  /**
   * Spring: {@code @Transactional} (fara propagation) se enlisteaza in tranzactia activa pe thread.
   * Quarkus: acelasi lucru — {@code TxType.REQUIRED} e default-ul.
   */
  @Transactional
  public void extracted() {
    new MyEntity("JPA3").persist();
    if (true) throw new RuntimeException("BUG🐞");
  }
}
