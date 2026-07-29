package victor.training.quarkus.g_async;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;
import victor.training.quarkus.g_async.drinks.Beer;
import victor.training.quarkus.g_async.drinks.Vodka;

/**
 * ZIUA 2: apelul HTTP catre alt serviciu.
 * <pre>
 *   Spring                                  | Quarkus
 *   ----------------------------------------|-------------------------------------------------
 *   RestTemplate (traditional)              | ❌ nu exista
 *   RestClient (blocant, ⭐ recomandat azi)  | QuarkusRestClientBuilder (programatic)
 *   WebClient (reactiv)                     | Mutiny + Uni&lt;T&gt; pe aceeasi interfata
 *   @FeignClient (declarativ, Spring Cloud) | @RegisterRestClient  ⭐ ASTA e default-ul in Quarkus
 *   client generat din OpenAPI              | quarkus-openapi-generator (la fel de bun)
 * </pre>
 * ⭐ Diferenta de filozofie: in Spring, clientul declarativ e o optiune (Feign, dependinta in plus).
 * In Quarkus e <b>modul standard</b>: aceeasi interfata JAX-RS descrie si serverul, si clientul.
 * <p>
 * URL-ul vine din {@code quarkus.rest-client.drinks.url} (numele "drinks" = configKey de mai jos),
 * la fel cum in Spring aveai {@code spring.cloud.openfeign.client.config.drinks.url}.
 */
@Path("/api")
@RegisterRestClient(configKey = "drinks")
public interface DrinksApiClient {

  @GET
  @Path("/beer/{type}")
  Beer getBeer(@PathParam("type") String type);

  @GET
  @Path("/vodka")
  Vodka getVodka();
}
