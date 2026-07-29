package victor.training.quarkus.i_panache;

import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.panache.common.Sort;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * ZIUA 2: persistenta unei entitati cu <b>Panache</b>, in stil <b>Active Record</b>.
 * <p>
 * Fata de {@link victor.training.quarkus.f_tx.MyEntity} (care extinde {@code PanacheEntityBase}
 * ca sa-si tina singura {@code @Id}), aici extindem {@link PanacheEntity}: primesti gratis
 * {@code public Long id} cu {@code @GeneratedValue}. Alege {@code PanacheEntityBase} doar cand
 * ai nevoie de un id al tau (natural, UUID, compus).
 * <pre>
 *   Spring Data JPA                                  | Panache (Active Record)
 *   -------------------------------------------------|-----------------------------------------
 *   @Entity + getteri/setteri + repo separat          | @Entity extends PanacheEntity, campuri PUBLICE
 *   userRepo.save(user)                               | user.persist()
 *   userRepo.findById(id).orElseThrow()               | User.findById(id)        (null daca lipseste)
 *   userRepo.findAll()                                | User.listAll()
 *   userRepo.count()                                  | User.count()
 *   userRepo.deleteById(id)                           | User.deleteById(id)
 *   List&lt;User&gt; findByEmailEndingWith(String s)         | ⛔ nu exista derived queries
 *                                                     | ⇒ static metoda + find("email like ?1", s)
 *   @Query("... order by name")                       | Sort.by("name") sau direct in fragment
 *   Pageable / PageRequest.of(0, 20)                  | .page(Page.of(0, 20))
 * </pre>
 * ⭐ Campurile publice NU sunt o scapare: Panache genereaza la build getter/setter si REscrie
 * accesele {@code user.name} in {@code user.getName()}, ca sa nu rupa lazy loading-ul. Vezi
 * bytecode-ul generat cu {@code unzip -l target/quarkus-app/.../generated-bytecode.jar}.
 * <p>
 * ⚠️ Doua capcane de tinut minte:
 * <ul>
 *   <li>metodele statice de scriere ({@code persist}, {@code delete}, {@code update}) cer
 *       tranzactie — vezi {@link UserService}; fara ea primesti
 *       {@code TransactionRequiredException} (citirile merg si fara, ca in Spring cu OSIV);</li>
 *   <li>{@code USER} e cuvant rezervat in H2 (si in Postgres) ⇒ tabelul se numeste {@code app_user}.
 *       Clasa ramane {@code User}, deci HQL-ul de mai jos scrie tot {@code User}.</li>
 * </ul>
 */
@Entity
@Table(name = "app_user")
public class User extends PanacheEntity {

  @NotBlank
  public String name;

  @NotBlank
  @Email
  public String email;

  public User() { // for hibernate only
  }

  public User(String name, String email) {
    this.name = name;
    this.email = email;
  }

  /**
   * ⭐ Metoda pe care Spring Data ti-ar fi generat-o din nume
   * ({@code List<User> findByEmailEndingWithOrderByName(String suffix)}).
   * In Panache o scrii tu — 1 linie de HQL, dar poti sa pui breakpoint in ea.
   * <p>
   * ⚠️ {@code find(...)} primeste un <b>fragment</b> de HQL: fara {@code select ... from User where}.
   * Parametrii sunt pozitionali ({@code ?1}) sau numiti ({@code :domain} + {@code Parameters.with(...)}),
   * NICIODATA concatenati in string (SQL injection e la fel de reala ca in Spring).
   */
  public static List<User> findByEmailDomain(String domain) {
    return list("email like ?1", Sort.by("name"), "%" + domain);
  }

  public static long countByEmailDomain(String domain) {
    return count("email like ?1", "%" + domain);
  }

  @Override
  public String toString() {
    return "User{id=" + id + ", name='" + name + "', email='" + email + "'}";
  }
}
