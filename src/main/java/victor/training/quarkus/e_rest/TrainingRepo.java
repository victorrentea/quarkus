package victor.training.quarkus.e_rest;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * ZIUA 2: Spring Data JPA vs Panache, in stil <b>Repository</b> (cel mai apropiat de ce stii).
 * <pre>
 *   Spring: interface TrainingRepo extends JpaRepository&lt;Training, Long&gt; { ... }
 *           ⇒ Spring genereaza implementarea la runtime, prin proxy dinamic
 *   Quarkus: class TrainingRepo implements PanacheRepository&lt;Training&gt;
 *           ⇒ e o CLASA, adnotata @ApplicationScoped; Quarkus ii genereaza metodele la build
 * </pre>
 * ⚠️ Diferente de retinut:
 * <ul>
 *   <li>NU exista <b>derived query methods</b> ({@code findByNameAndTeacherIdOrderByStartDate}).
 *       Scrii fragmentul de query: {@code find("name = ?1", name)}.</li>
 *   <li>{@code findById} intoarce entitatea sau <b>null</b>, nu {@code Optional}
 *       (ai {@code findByIdOptional} daca vrei Optional).</li>
 *   <li>{@code save()} nu exista: {@code persist()}. Si oricum, pentru o entitate deja
 *       managed nu-ti trebuie (dirty checking — vezi PlayJpa).</li>
 *   <li>Query-urile custom cu {@code @Query} devin {@code find("...")}; {@code @Modifying} ⇒ {@code update("...")}.</li>
 *   <li>{@code @Lock(PESSIMISTIC_WRITE)} ⇒ {@code find(...).withLock(LockModeType.PESSIMISTIC_WRITE)}.</li>
 * </ul>
 * ⭐ Daca migrezi cod existent si nu vrei sa rescrii repo-urile: exista extensia
 * {@code quarkus-spring-data-jpa}, care intelege {@code JpaRepository} + derived queries.
 * E o punte buna de migrare, dar nu e "modul Quarkus".
 */
@ApplicationScoped
public class TrainingRepo implements PanacheRepository<Training> {

  public Training getByName(String name) {
    return find("name", name).firstResult();
  }

  public long countByNameAndIdNot(String name, Long id) {
    return count("name = ?1 and id <> ?2", name, id);
  }
}
