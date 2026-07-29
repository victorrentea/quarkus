package victor.training.quarkus.e_rest;

import jakarta.ws.rs.QueryParam;

/**
 * Obiect de criterii legat din query params. Spring il lega implicit (data binding);
 * Quarkus cere {@code @BeanParam} pe parametru + {@code @QueryParam} pe fiecare camp.
 * <p>
 * Verifica: {@code GET /api/trainings/search?name=Quarkus&limit=5}
 */
public class TrainingSearchCriteria {
  @QueryParam("name")
  public String name;

  @QueryParam("teacherId")
  public Long teacherId;
}
