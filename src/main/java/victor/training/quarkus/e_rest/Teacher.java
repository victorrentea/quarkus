package victor.training.quarkus.e_rest;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

@Entity
public class Teacher {
  @Id
  @GeneratedValue
  public Long id;
  public String name;

  public Teacher() {
  }

  public Teacher(Long id) {
    this.id = id;
  }
}
