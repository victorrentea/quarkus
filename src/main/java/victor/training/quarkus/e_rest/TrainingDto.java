package victor.training.quarkus.e_rest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * ZIUA 1: validarea DTO-urilor.
 * ⭐ Adnotarile sunt <b>exact aceleasi</b> (jakarta.validation) — Bean Validation e standard,
 * implementat de Hibernate Validator si in Spring, si in Quarkus.
 * <p>
 * ⚠️ Ce difera: <b>grupurile de validare</b>.
 * Spring avea {@code @Validated(Final.class)} pe controller ca sa activeze un grup.
 * In Quarkus, {@code @Valid} din JAX-RS nu suporta grupuri. Variante:
 * <ol>
 *   <li>validare programatica: {@code validator.validate(dto, Final.class)} (Validator injectat)</li>
 *   <li>doua DTO-uri / doua endpoint-uri (deseori mai cinstit oricum)</li>
 * </ol>
 */
public class TrainingDto {
  public Long id;

  @NotBlank
  @Size(min = 3, max = 100)
  public String name;

  public String description;

  @NotNull
  public Long teacherId;

  @NotNull
  public LocalDate startDate;

  public Long version;

  public TrainingDto() {
  }

  public TrainingDto(Training training) {
    id = training.id;
    name = training.name;
    description = training.description;
    startDate = training.startDate;
    teacherId = training.teacher == null ? null : training.teacher.id;
    version = training.version;
  }
}
