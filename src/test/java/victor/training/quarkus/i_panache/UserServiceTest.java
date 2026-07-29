package victor.training.quarkus.i_panache;

import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ZIUA 3 (testare): cum testezi persistenta in Quarkus.
 * <pre>
 *   Spring                                     | Quarkus
 *   -------------------------------------------|--------------------------------------------------
 *   @DataJpaTest (slice)                       | @QuarkusTest  (nu exista slices — porneste in ~1s)
 *   @Transactional pe test = rollback la final | ⭐ @TestTransaction  (⚠️ @Transactional NU face rollback)
 *   @Sql("data.sql")                           | import.sql, incarcat o data la pornire
 *   @Testcontainers + @Container               | Dev Services (aici e H2 in-memory)
 * </pre>
 * ⚠️ Capcana: in Quarkus, {@code @Transactional} pe o metoda de test <b>comite</b>. Adnotarea care
 * face rollback la final se numeste {@link TestTransaction} — daca o uiti, testele urmatoare
 * gasesc datele lasate in urma si "merge la mine, dar nu si in CI".
 */
@QuarkusTest
class UserServiceTest {

  @Inject
  UserService userService;

  /** Datele vin din import.sql: Ana + Bogdan pe gmail, Cristi pe yahoo. */
  @Test
  void getGmailUsers_doarDomeniulCerut_ordonatDupaNume() {
    List<User> users = userService.getGmailUsers();

    assertThat(users).isNotEmpty();
    assertThat(users).allSatisfy(u -> assertThat(u.email).endsWith("@gmail.com"));
    assertThat(users).extracting(u -> u.name).contains("Ana", "Bogdan");
    assertThat(users).extracting(u -> u.email).doesNotContain("cristi@yahoo.com");
    assertThat(users).extracting(u -> u.name).isSorted();   // Sort.by("name")
  }

  /**
   * ⭐ {@code @TestTransaction}: tot ce scrie testul face rollback la final,
   * deci testele nu se murdaresc intre ele.
   */
  @Test
  @TestTransaction
  void register_persistaSiPopuleazaId() {
    long inainte = User.countByEmailDomain("@gmail.com");

    User user = userService.register("Dan", "dan@gmail.com");

    assertThat(user.id).isNotNull();   // ⚠️ id-ul e null pana la persist()
    assertThat(User.<User>findById(user.id).name).isEqualTo("Dan");
    assertThat(User.countByEmailDomain("@gmail.com")).isEqualTo(inainte + 1);
  }

  /** ⭐ Dirty checking: rename() nu cheama persist(), si totusi UPDATE-ul pleaca. */
  @Test
  @TestTransaction
  void rename_faraPersist_totusiSalveaza() {
    User user = userService.register("Emil", "emil@gmail.com");

    userService.rename(user.id, "Emil cel Nou");

    // orice query forteaza flush ⇒ UPDATE-ul chiar pleaca la DB, desi n-am chemat persist()
    assertThat(User.count("name = ?1", "Emil cel Nou")).isEqualTo(1);
  }

  @Test
  @TestTransaction
  void delete_siApoiFindById_daNull() {
    User user = userService.register("Flaviu", "flaviu@gmail.com");

    assertThat(userService.deleteUser(user.id)).isTrue();

    // ⚠️ Panache intoarce null, nu Optional.empty()
    assertThat(User.<User>findById(user.id)).isNull();
  }

  @Test
  void rename_peIdInexistent_aruncaNoSuchElement() {
    assertThatThrownBy(() -> userService.rename(-1L, "X"))
        .isInstanceOf(java.util.NoSuchElementException.class);
  }
}
