package victor.training.quarkus.f_tx;

import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.event.TransactionPhase;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.List;

import static jakarta.transaction.Transactional.TxType.NOT_SUPPORTED;
import static jakarta.transaction.Transactional.TxType.REQUIRES_NEW;

/**
 * ZIUA 2: propagarea tranzactiilor. Aceleasi 3 scenarii ca in spring-transaction/propagation,
 * scrise in Quarkus.
 * <pre>
 *   Spring Propagation.*   | jakarta.transaction.Transactional.TxType.*
 *   -----------------------|--------------------------------------------
 *   REQUIRED (default)     | REQUIRED (default)
 *   REQUIRES_NEW           | REQUIRES_NEW
 *   SUPPORTS               | SUPPORTS
 *   NOT_SUPPORTED          | NOT_SUPPORTED
 *   MANDATORY              | MANDATORY
 *   NEVER                  | NEVER
 *   NESTED                 | ❌ NU EXISTA (JTA n-are savepoints) — in Spring oricum era rar si periculos
 * </pre>
 * Sfatul ramane cel de ieri: <b>tranzactii secventiale, nu imbricate</b>. REQUIRES_NEW e ultima
 * solutie, nu prima — si costa o a doua conexiune din pool cat timp prima e suspendata.
 */
@ApplicationScoped
public class Propagation {
  private static final Logger log = Logger.getLogger(Propagation.class);

  @Inject AuditService audit;
  @Inject SlowReport report;

  /** #1 Auditul supravietuieste rollback-ului tranzactiei principale. */
  @Transactional
  public void doBusinessAndAudit() {
    audit.log("am inceput");
    if (true) throw new RuntimeException("business a esuat");
    // ⇒ business = rollback, dar linia de audit ramane in DB
  }

  /** #2 Import in lot: un element stricat nu darama tot lotul. */
  @Transactional
  public int importAll(List<String> names) {
    int ok = 0;
    for (String name : names) {
      try {
        audit.saveInNewTx(name);   // REQUIRES_NEW
        ok++;
      } catch (RuntimeException e) {
        log.warnf("Sar peste %s: %s", name, e.getMessage());
      }
    }
    return ok;
  }

  /**
   * #3 Operatie lenta care NU trebuie sa tina conexiunea ocupata.
   * ⭐ E cazul de "connection pool starvation" discutat ieri: 20 de conexiuni (Agroal default),
   * un raport de 10s in mijlocul tranzactiei si tot pool-ul e blocat.
   */
  @Transactional
  public void withSlowPart() {
    audit.log("inainte de raport");
    report.generate();   // NOT_SUPPORTED: suspenda tranzactia, elibereaza conexiunea
    audit.log("dupa raport");
  }

  /**
   * ⭐ Echivalentul lui {@code @TransactionalEventListener(phase = AFTER_COMMIT)} din Spring,
   * dar e CDI standard, nu ceva specific frameworkului: {@code @Observes(during = AFTER_SUCCESS)}.
   * Alte faze: BEFORE_COMPLETION, AFTER_COMPLETION, AFTER_FAILURE, IN_PROGRESS.
   */
  void onOrderPlaced(@Observes(during = TransactionPhase.AFTER_SUCCESS) String event) {
    log.infof("Rulez DUPA commit, deci pot trimite mailul in siguranta: %s", event);
  }
}

@ApplicationScoped
class AuditService {
  @Transactional(REQUIRES_NEW)
  public void log(String message) {
    new MyEntity("AUDIT: " + message + " " + System.nanoTime()).persist();
  }

  @Transactional(REQUIRES_NEW)
  public void saveInNewTx(String name) {
    new MyEntity(name).persist();
  }
}

@ApplicationScoped
class SlowReport {
  @Transactional(NOT_SUPPORTED)
  public void generate() {
    // aici NU exista tranzactie => conexiunea din pool a fost eliberata
    assert !QuarkusTransaction.isActive();
  }
}
