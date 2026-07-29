package victor.training.quarkus.e_rest;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

/**
 * ZIUA 2: REST-ificarea controllerului.
 * <pre>
 *   Spring MVC                            | Jakarta REST (JAX-RS) in Quarkus
 *   --------------------------------------|--------------------------------------------------
 *   @RestController                       | (nimic - @Path e de ajuns)
 *   @RequestMapping("/api/trainings")     | @Path("/api/trainings")
 *   @GetMapping / @PostMapping / ...      | @GET / @POST / @PUT / @DELETE  + @Path pe metoda
 *   @PathVariable Long id                 | @PathParam("id") Long id      ⚠️ numele e OBLIGATORIU
 *   @RequestParam String q                | @QueryParam("q") String q
 *   @RequestBody TrainingDto dto          | (parametrul fara adnotare = body)  ⭐ mai putin zgomot
 *   obiect de criterii legat automat      | @BeanParam TrainingSearchCriteria
 *   @RequestHeader                        | @HeaderParam
 *   produces = APPLICATION_JSON_VALUE     | @Produces(MediaType.APPLICATION_JSON)  (default in Quarkus REST)
 *   ResponseEntity&lt;T&gt;                     | Response  sau  RestResponse&lt;T&gt;  (⭐ type-safe)
 *   @ResponseStatus(CREATED)              | @ResponseStatus(201) (org.jboss.resteasy.reactive)
 *   @Valid @RequestBody                   | @Valid (identic — e tot jakarta.validation)
 * </pre>
 * ⚠️ Capcana: {@code @PathParam("id")} cere numele explicit; in Spring {@code @PathVariable} il
 * ghicea din numele parametrului. Daca uiti numele, primesti 404 sau null, nu eroare de compilare.
 * <p>
 * ⭐ Bonus fata de Spring: <b>Dev UI</b> ({@code /q/dev}) si <b>Swagger UI</b> pornit automat in dev
 * daca adaugi extensia {@code quarkus-smallrye-openapi} — zero configurare.
 */
@Path("/api/trainings")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TrainingResource {

  @Inject
  TrainingService trainingService;

  @GET
  public List<TrainingDto> getAllTrainings() {
    return trainingService.getAllTrainings();
  }

  @GET
  @Path("/{id}")
  public TrainingDto getTrainingById(@PathParam("id") Long id) {
    return trainingService.getTrainingById(id);
  }

  @POST
  public void createTraining(@Valid TrainingDto dto) {
    trainingService.createTraining(dto);
  }

  @PUT
  @Path("/{id}")
  public void updateTraining(@PathParam("id") Long id, @Valid TrainingDto dto) {
//    Thread.sleep(10000);
    trainingService.updateTraining(id, dto);
  }

  @DELETE
  @Path("/{id}")
  public void deleteTrainingById(@PathParam("id") Long id) {
    trainingService.deleteById(id);
  }

  /**
   * Spring: {@code List<TrainingDto> searchCuGet(TrainingSearchCriteria criteria)} — obiectul
   * de criterii se lega automat din query params.
   * Quarkus: la fel, dar trebuie sa spui {@code @BeanParam}.
   */
  @GET
  @Path("/search")
  public List<TrainingDto> search(@BeanParam TrainingSearchCriteria criteria,
                                  @QueryParam("limit") Integer limit) {
    return trainingService.getAllTrainings().stream()
        .filter(t -> criteria.name == null || t.name.toLowerCase().contains(criteria.name.toLowerCase()))
        .limit(limit == null ? Long.MAX_VALUE : limit)
        .toList();
  }
}
