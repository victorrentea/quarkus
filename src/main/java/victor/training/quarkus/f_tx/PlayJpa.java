package victor.training.quarkus.f_tx;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.hibernate.Session;
import org.jboss.logging.Logger;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/**
 * ZIUA 2: write-behind, dirty checking, lazy loading — <b>identice</b>, e acelasi Hibernate.
 * Diferenta e in ce se vede si ce te protejeaza.
 */
@Path("/jpa")
@ApplicationScoped
public class PlayJpa {
  private static final Logger log = Logger.getLogger(PlayJpa.class);

  @Inject EntityManager em;
  @Inject ManagedExecutor executor;

  /**
   * <b>flush ≠ commit</b>: INSERT-ul pleaca la DB dupa ultima linie a metodei, inainte de COMMIT.
   * ⇒ "--- End of method ---" apare in log INAINTEA insert-ului, exact ca ieri.
   * ⭐ In Quarkus vezi SQL-ul fara p6spy: quarkus.hibernate-orm.log.sql + log.bind-parameters.
   */
  @GET
  @Path("/write-behind")
  @Transactional
  public String writeBehind() {
    new MyEntity("ONE-" + System.nanoTime()).addTag("tag1").persist();
    log.info("--- End of method ---");
    return "uita-te in log: unde apare INSERT-ul?";
  }

  /**
   * <b>Dirty checking</b>: entitate incarcata in tranzactie + setX(...) ⇒ UPDATE la commit,
   * FARA persist()/save(). Hibernate tine o copie a starii initiale si compara camp cu camp.
   */
  @GET
  @Path("/auto-save")
  @Transactional
  public String autoSave() {
    MyEntity e = MyEntity.findById(1L);
    e.name = "Different-" + System.nanoTime();
    return "n-am chemat persist(), dar UPDATE-ul tot pleaca";
  }

  /**
   * ⚠️ {@code @Transactional(readOnly = true)} <b>NU EXISTA</b> in {@code jakarta.transaction}.
   * <p>
   * In Spring era motivul real pentru care puneai {@code readOnly=true} pe citiri: Hibernate
   * trecea pe {@code FlushMode.MANUAL} si nu mai facea dirty checking. Aici il ceri manual —
   * vezi prima linie a metodei.
   * <p>
   * <b>Lazy loading</b> in schimb functioneaza la fel ca in Spring: sesiunea Hibernate e legata de
   * <b>contextul de request</b> (nu doar de tranzactie), deci un SELECT lazy merge oriunde in request.
   * Vezi {@link #lazyWithoutTx} si {@link #lazyOnOtherThread} pentru granitele exacte.
   */
  @GET
  @Path("/lazy")
  @Transactional
  public String lazyLoading() {
    // Echivalentul lui @Transactional(readOnly = true): Hibernate trece pe FlushMode.MANUAL
    // si nu mai face dirty checking la commit.
    em.unwrap(Session.class).setDefaultReadOnly(true);

    MyEntity e = MyEntity.findById(1L);
    log.infof("Name: %s", e.name);
    log.infof("Tags (SELECT emis abia ACUM): %s", e.tags);
    return e.name + " " + e.tags;
  }

  /**
   * ⭐ SURPRIZA (verificata, nu presupusa): fara {@code @Transactional}, {@code ?tags=true}
   * <b>MERGE</b> — lazy loading-ul emite SELECT-ul si intoarce 200.
   * <p>
   * Motivul: in Quarkus, {@code EntityManager}/{@code Session} e legat de <b>request scope</b>,
   * nu doar de tranzactie. Adica ai, de facto, echivalentul lui <b>open-session-in-view</b>
   * din Spring Boot (unde e {@code true} by default), doar ca nu se numeste asa si nu-l opresti
   * dintr-o proprietate.
   * <p>
   * ⚠️ Ce NU merge fara tranzactie: <b>scrierile</b>. Dirty checking-ul n-are ce sa dea commit,
   * iar un {@code persist()} arunca {@code TransactionRequiredException}.
   * <p>
   * ⚠️ Si granita reala a sesiunii nu e tranzactia, ci <b>contextul de request</b> —
   * vezi {@link #lazyOnOtherThread}, unde iesirea din context chiar rupe totul.
   */
  @GET
  @Path("/lazy-fara-tx")
  public String lazyWithoutTx(@QueryParam("tags") boolean withTags) {
    MyEntity e = MyEntity.findById(1L);
    return "name=" + e.name + (withTags ? " tags=" + e.tags : "");
  }

  /**
   * ⭐⭐ Demo-ul care leaga ziua 2 de Quarkus. Acelasi lazy loading, pe ALT THREAD, in doua feluri:
   * <pre>
   *   GET /jpa/lazy-alt-thread?managed=true   → MERGE. ManagedExecutor propaga contextul de request,
   *                                             deci sesiunea Hibernate ajunge si pe threadul worker.
   *   GET /jpa/lazy-alt-thread?managed=false  → 💥 ContextNotActiveException.
   *                                             CompletableFuture.supplyAsync fara executor =
   *                                             ForkJoinPool.commonPool, care NU propaga nimic.
   * </pre>
   * ⇒ E exact regula de ieri, confirmata si aici: <b>niciodata un {@code *Async(...)} fara executor</b>.
   * Diferenta e ca in Spring trebuia sa scrii tu {@code TaskDecorator}-ul ca sa nu pierzi contextul;
   * in Quarkus, {@link ManagedExecutor} il propaga singur.
   */
  @GET
  @Path("/lazy-alt-thread")
  public String lazyOnOtherThread(@QueryParam("managed") boolean managed) throws Exception {
    Supplier<String> work = () -> {
      try {
        MyEntity e = MyEntity.findById(1L);
        return "OK, tags=" + e.tags;
      } catch (RuntimeException ex) {
        return "💥 " + ex.getClass().getSimpleName();
      }
    };
    return managed
        ? executor.supplyAsync(work).get()            // context propagat ⭐
        : CompletableFuture.supplyAsync(work).get();  // ForkJoinPool.commonPool ⇒ fara context
  }

  /**
   * Scrieri in masa: {@code @Modifying @Query} din Spring Data ⇒ {@code update(...)} in Panache.
   * (SQL nativ ramane last resort si aici: {@code em.createNativeQuery(...)}.)
   */
  @GET
  @Path("/bulk")
  @Transactional
  public long bulkUpdate() {
    return PanacheEntityBase.update("name = ?1 where name like ?2", "RENAMED", "ONE-%");
  }
}
