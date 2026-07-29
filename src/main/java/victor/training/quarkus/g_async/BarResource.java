package victor.training.quarkus.g_async;

import io.micrometer.core.annotation.Timed;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.jboss.logging.Logger;
import victor.training.quarkus.g_async.drinks.Beer;
import victor.training.quarkus.g_async.drinks.DillyDilly;
import victor.training.quarkus.g_async.drinks.Vodka;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;

/**
 * ZIUA 2: doua apeluri remote independente, pornite in paralel (1s + 1s ⇒ 1s).
 * <p>
 * Spring: {@code supplyAsync(drinksClient::pourBeer, poolBar)} cu {@code ThreadPoolTaskExecutor}
 * definit intr-un {@code @Bean} + {@code @ConfigurationProperties("pool.bar")} + {@code TaskDecorator}.
 * <p>
 * Quarkus: {@link ManagedExecutor} injectat. Nu-l definesti, nu-l configurezi cu cod,
 * si <b>propaga contextul (trace id, MDC, security) fara sa ceri</b>.
 */
@Path("/api/drink")
public class BarResource {
  private static final Logger log = Logger.getLogger(BarResource.class);

  @Inject DrinksClient drinksClient;

  /**
   * ⚠️ ASTA e inlocuitorul lui {@code ThreadPoolTaskExecutor poolBar}.
   * Tunat din {@code quarkus.thread-pool.*} in application.properties.
   * Vrei un pool separat, dedicat? {@code @Inject @NamedInstance("pool-bar") ManagedExecutor}
   * sau {@code ManagedExecutor.builder().maxAsync(2).build()} intr-un {@code @Produces}.
   */
  @Inject ManagedExecutor executor;

  @GET
  @RunOnVirtualThread
  @Timed   // aceeasi adnotare Micrometer ca in Spring; metrica apare in /q/metrics
  public DillyDilly drink() throws Exception {
    log.debug("Submitting my order");

    var beerPromise = CompletableFuture.supplyAsync(drinksClient::pourBeer, executor);
    var vodkaPromise = CompletableFuture.supplyAsync(drinksClient::pourVodka, executor);

    Beer beer = beerPromise.get();     // 1s 🥺 — blocheaza thread-ul de request
    Vodka vodka = vodkaPromise.get();  // 0s

    drinksClient.sendNotification("Dilly");  // fire-and-forget pe event bus
    log.debug("HTTP thread released");
    return new DillyDilly(beer, vodka);
  }

  @GET
  @Path("/nonblocking")
  public CompletionStage<DillyDilly> drinkNeblocant() {
//    Thread.sleep(1000);//l-ai nenorocit pe quarkus ca el crede ca e endpoint non blocant inturcat intoarce primitive future
    var beer = CompletableFuture.supplyAsync(drinksClient::pourBeer, executor);
    var vodka = CompletableFuture.supplyAsync(drinksClient::pourVodka, executor);
    return beer.thenCombine(vodka, DillyDilly::new);

  }

  /**
   * ⭐ Varianta pe care Spring nu ti-o da dintr-o adnotare: endpoint-ul ruleaza pe un
   * <b>thread virtual</b>. Blocarea devine ieftina, deci "1s + 1s secvential" nu mai consuma
   * un thread de platforma. Nu inlocuieste paralelizarea, dar schimba costul blocarii.
   */
  @GET
  @Path("/virtual")
  @RunOnVirtualThread
  public DillyDilly drinkOnVirtualThread() {
    log.debugf("Rulez pe: %s (isVirtual=%s)", Thread.currentThread(), Thread.currentThread().isVirtual());
    return new DillyDilly(drinksClient.pourBeer(), drinksClient.pourVodka());
  }
}
