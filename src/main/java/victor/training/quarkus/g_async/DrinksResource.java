package victor.training.quarkus.g_async;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import org.jboss.logging.Logger;
import victor.training.quarkus.g_async.drinks.Beer;
import victor.training.quarkus.g_async.drinks.Vodka;

/** "Serviciul remote" — ca in Spring, ruleaza in acelasi proces ca sa nu pornim doua aplicatii. */
@Path("/api")
public class DrinksResource {
  private static final Logger log = Logger.getLogger(DrinksResource.class);

  @GET
  @Path("/beer/{type}")
  public Beer beer(@PathParam("type") String type) {
    log.info("Remote service: pouring beer");
    Sleep.millis(1000);
    return new Beer(type);
  }

  @GET
  @Path("/vodka")
  public Vodka vodka() {
    log.info("Remote service: pouring vodka");
    Sleep.millis(1000);
    return new Vodka();
  }
}
