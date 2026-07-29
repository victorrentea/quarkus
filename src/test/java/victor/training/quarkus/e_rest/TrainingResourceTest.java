package victor.training.quarkus.e_rest;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.NoSuchElementException;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;

/**
 * ZIUA 3 (testare), pe scurt: cum arata acelasi test de integrare in Quarkus.
 * <pre>
 *   Spring                                   | Quarkus
 *   -----------------------------------------|-------------------------------------------------
 *   @SpringBootTest(webEnvironment=RANDOM)   | @QuarkusTest        (porneste app-ul o data, per JVM)
 *   @AutoConfigureMockMvc + MockMvc          | RestAssured (inclus)
 *   @MockBean                                | @InjectMock         (Mockito, quarkus-junit5-mockito)
 *   @SpyBean                                 | @InjectSpy
 *   @TestPropertySource / @DynamicPropertySource | @TestProfile     (clasa, nu string-uri)
 *   @Testcontainers + @Container manual      | ⭐ Dev Services: containerul porneste SINGUR
 *   @DataJpaTest / slice tests               | (nu exista slices - contextul e oricum pornit in ~1s)
 *   context caching intre teste              | acelasi context, cu restart doar la schimbare de profil
 * </pre>
 * ⭐ Diferenta care se simte: <b>Dev Services</b>. Sterge {@code quarkus.datasource.jdbc.url} si
 * Quarkus porneste singur un Postgres in Testcontainers, si in {@code quarkus:dev}, si in teste.
 * Zero cod de infrastructura in proiect.
 * <p>
 * ⚠️ {@code @QuarkusTest} porneste aplicatia <b>o singura data</b>. Un {@code @TestProfile} diferit
 * forteaza restart — deci grupeaza testele pe profile, exact cum in Spring grupai pe configuratii
 * ca sa nu spargi cache-ul de context.
 */
@QuarkusTest
class TrainingResourceTest {

  @InjectMock          // Spring: @MockBean
  TrainingService trainingService;

  @Inject
  TrainingRepo repo;   // beanurile reale se injecteaza normal

  @Test
  void getById_inexistent_da404() {
    when(trainingService.getTrainingById(99L)).thenThrow(new NoSuchElementException("Training 99"));

    given()
        .when().get("/api/trainings/99")
        .then().statusCode(404)
        .body(containsString("Nu-i"));
  }

  @Test
  void post_cuNumeGol_da400() {
    given()
        .contentType(ContentType.JSON)
        .body("""
            {"name": "", "teacherId": 1, "startDate": "2026-07-29"}
            """)
        .when().post("/api/trainings")
        .then().statusCode(400);
  }
}
