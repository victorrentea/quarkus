package victor.training.quarkus.i_panache;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;

/**
 * ZIUA 3: acelasi stil de test de integrare ca {@code e_rest/TrainingResourceTest} —
 * {@code @QuarkusTest} + RestAssured, fara MockMvc si fara TestRestTemplate.
 * <p>
 * ⚠️ Testul asta chiar scrie in baza (nu poti pune {@code @TestTransaction} peste un apel HTTP:
 * serverul ruleaza pe alt thread, deci in alta tranzactie). De aceea isi <b>sterge</b> singur
 * randul la final — exact ce faceai si in Spring cand testai prin HTTP.
 */
@QuarkusTest
class UserResourceTest {

  @Test
  void getGmail_intoarceDoarUseriDeGmail() {
    given()
        .when().get("/api/users/gmail")
        .then().statusCode(200)
        .body("email", everyItem(endsWith("@gmail.com")))
        .body("name", hasItem("Ana"));
  }

  @Test
  void postApoiDelete_ciclulCompletPrinHTTP() {
    Integer id = given()
        .contentType(ContentType.JSON)
        .body("""
            {"name":"Test User","email":"test.user@yahoo.com"}
            """)
        .when().post("/api/users")
        .then().statusCode(200)
        .body("id", notNullValue())
        .extract().path("id");

    given()
        .when().get("/api/users")
        .then().statusCode(200)
        .body("email", hasItem("test.user@yahoo.com"));

    given()
        .when().delete("/api/users/" + id)
        .then().statusCode(200);
  }
}
