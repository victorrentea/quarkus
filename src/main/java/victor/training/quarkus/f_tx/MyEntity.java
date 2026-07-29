package victor.training.quarkus.f_tx;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * ZIUA 2: aceeasi entitate ca in spring-transaction, dar in stil <b>Active Record</b> (Panache).
 * <p>
 * ⚠️ Adnotarile JPA sunt <b>identice</b> — e acelasi Hibernate. Tot ce am vazut ieri despre
 * write-behind, dirty checking, flush ≠ commit, lazy loading e neschimbat.
 * Se schimba doar API-ul prin care ceri datele.
 * <pre>
 *   Spring Data JPA                        | Panache (Active Record)     | Panache (Repository)
 *   ---------------------------------------|-----------------------------|--------------------------
 *   repo.save(e)                           | e.persist()                 | repo.persist(e)
 *   repo.findById(id).orElseThrow()        | MyEntity.findById(id)       | repo.findById(id)
 *   repo.findAll()                         | MyEntity.listAll()          | repo.listAll()
 *   repo.deleteById(id)                    | MyEntity.deleteById(id)     | repo.deleteById(id)
 *   findByNameAndAgeGreaterThan(n, a)      | find("name = ?1 and age > ?2", n, a)
 *   @Query("...")                          | find("...") - HQL simplificat ("from X where" e optional)
 *   Pageable                               | .page(Page.of(0, 20))
 *   repo.flush()                           | MyEntity.flush()
 * </pre>
 * ⭐ Quarkus NU genereaza query-uri din numele metodei. Nu exista "derived query methods".
 * Scrii intotdeauna fragmentul de HQL — mai putina magie, dar si mai putin zgomot.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "NAME", name = "UQ_NAME"))
public class MyEntity extends PanacheEntityBase {

  @Id
  @GeneratedValue
  public Long id;   // ⚠️ Panache: campuri publice. Genereaza el getter/setter la build.

  @NotNull
  @Column
  public String name;

  @ElementCollection   // LAZY by default => vezi capcana din PlayJpa.lazyLoading()
  @CollectionTable(name = "MyEntity_tags", joinColumns = @JoinColumn(name = "MyEntity_id"))
  @Column(name = "tag")
  public List<String> tags = new ArrayList<>();

  protected MyEntity() { // for hibernate only
  }

  public MyEntity(String name) {
    this.name = name;
  }

  public MyEntity addTag(String tag) {
    tags.add(tag);
    return this;
  }

  /** Echivalentul unei metode custom din interfata Spring Data — dar scrisa, nu derivata din nume. */
  public static MyEntity findByName(String name) {
    return find("name", name).firstResult();
  }

  @Override
  public String toString() {
    return "MyEntity{id=" + id + ", name='" + name + "'}";
  }
}
