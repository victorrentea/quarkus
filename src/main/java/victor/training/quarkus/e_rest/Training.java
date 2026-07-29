package victor.training.quarkus.e_rest;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Version;

import java.time.LocalDate;

@Entity
public class Training {
  @Id
  @GeneratedValue
  public Long id;

  public String name;
  public String description;
  public LocalDate startDate;

  /** ⚠️ LAZY + fara open-session-in-view = LazyInitializationException daca il atingi in afara tx. */
  @ManyToOne(fetch = FetchType.LAZY)
  public Teacher teacher;

  @Version
  public Long version;
}
