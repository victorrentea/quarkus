package victor.training.quarkus.i_panache;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.NoSuchElementException;

/**
 * ZIUA 2: acelasi serviciu ca in Spring, dar fara repository injectat.
 * <pre>
 *   Spring                                    | Quarkus (Panache Active Record)
 *   ------------------------------------------|--------------------------------------------------
 *   @Service                                  | @ApplicationScoped   (nu exista stereotipuri)
 *   @Autowired UserRepository userRepo         | (niciun camp: apelezi static pe entitate)
 *   @Transactional (org.springframework...)    | @Transactional (jakarta.transaction)
 *   userRepo.save(u)                           | u.persist()
 * </pre>
 * ⚠️ "Fara repository" nu inseamna "fara tranzactii": <b>scrierile tot cer {@code @Transactional}</b>.
 * Citirile merg si fara, pentru ca sesiunea Hibernate e legata de contextul de request
 * (echivalentul lui open-session-in-view) — vezi {@code f_tx/PlayJpa}.
 * <p>
 * ⭐ Si observa {@link #rename}: nicio chemare de {@code persist()}, UPDATE-ul pleaca la commit
 * prin <b>dirty checking</b>. E acelasi Hibernate ca in Spring, deci si regulile sunt aceleasi.
 */
@ApplicationScoped
public class UserService {
  private static final Logger log = Logger.getLogger(UserService.class);

  public List<User> getGmailUsers() {
    // You call the static methods directly on the Entity class
    return User.findByEmailDomain("@gmail.com");
  }

  public List<User> getAllUsers() {
    return User.listAll(); // fara tranzactie: citirea merge
  }

  /** Scriere ⇒ obligatoriu tranzactie. Fara ea: {@code TransactionRequiredException}. */
  @Transactional
  public User register(String name, String email) {
    User user = new User(name, email);
    user.persist();   // Spring: userRepo.save(user)
    log.infof("Am inregistrat %s (id-ul e populat abia acum: %d)", email, user.id);
    return user;
  }

  /** ⭐ Dirty checking: fara {@code persist()}, UPDATE-ul pleaca la commit. */
  @Transactional
  public void rename(Long id, String newName) {
    User user = User.findById(id);   // ⚠️ intoarce null, nu Optional (ai si findByIdOptional)
    if (user == null) {
      throw new NoSuchElementException("User " + id);   // ⇒ 404, vezi e_rest/RestExceptionMappers
    }
    user.name = newName;
  }

  @Transactional
  public boolean deleteUser(Long id) {
    return User.deleteById(id);
  }
}
