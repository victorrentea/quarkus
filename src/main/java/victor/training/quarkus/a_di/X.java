package victor.training.quarkus.a_di;

import io.quarkus.arc.All;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.jboss.logging.Logger;

import java.util.List;

/**
 * ZIUA 1: injectie, stereotipuri, List&lt;Interfata&gt;, @Lazy.
 *
 * <h3>1. Stereotipuri</h3>
 * Spring are 4 stereotipuri decorative (@Component/@Service/@Repository/@RestController),
 * toate acelasi lucru. CDI are UN singur concept: <b>scope</b>, si el chiar schimba comportamentul:
 * <pre>
 *   @ApplicationScoped  = singleton LENES, cu client proxy   ⭐ default-ul recomandat
 *   @Singleton          = singleton EAGER-ish, FARA proxy    (mai rapid, dar fara lazy/circular)
 *   @RequestScoped      = un obiect per request HTTP         (nu exista in Spring Boot fara efort)
 *   @Dependent          = un obiect NOU per punct de injectie ⚠️ ASTA E DEFAULT-UL CDI
 * </pre>
 * ⚠️ Capcana #1 pentru un dev de Spring: in Spring default = singleton;
 * in CDI, o clasa fara adnotare de scope e @Dependent = "prototype".
 * Vezi {@link Scopes}.
 *
 * <h3>2. @RestController</h3>
 * Nu exista. Endpoint-urile sunt JAX-RS: @Path pe clasa, @GET/@POST pe metoda.
 * O clasa cu @Path e automat bean (scope implicit @Singleton in Quarkus REST).
 *
 * <h3>3. @Lazy</h3>
 * Nu exista si nu-ti trebuie: @ApplicationScoped ESTE lazy (se instantiaza la primul apel real,
 * prin client proxy). Inversul e ce trebuie cerut explicit: @Startup = "instantiaza la pornire".
 */
@Path("/di")
@ApplicationScoped
public class X {
  private static final Logger log = Logger.getLogger(X.class);

  private final Y y;

  /**
   * Spring: {@code private final List<MailService> toate;} — Spring umple lista cu toate implementarile.
   * Quarkus: ai nevoie de {@code @All}, altfel CDI incearca sa gaseasca UN bean de tip List&lt;MailService&gt;.
   * ⚠️ {@code @All List<T>} e sortata dupa @Priority DESCRESCATOR (invers fata de @Order din Spring!).
   */
  @All
  List<MailService> toateImplementarile;

  /**
   * Echivalentul lui ApplicationContext.getBean(X.class) = {@code Instance<T>} (lookup programatic,
   * lenes, cu .isResolvable() / .isAmbiguous() in loc de exceptii).
   */
  private final Instance<Sloth> sloth;

  /**
   * Constructor injection: la fel ca in Spring, si la fel de recomandata.
   * ⚠️ DIFERENTA: nu ai nevoie de Lombok @RequiredArgsConstructor pentru ca in Quarkus
   * <b>field injection e la fel de sigura</b> - se rezolva la build, nu prin reflection la runtime,
   * si o poti testa cu constructorul... ei bine, nu. De aceea constructor injection ramane preferata.
   * ⚠️ Un singur constructor => @Inject e optional (ca in Spring 4.3+).
   */
  public X(Y y, Instance<Sloth> sloth) {
    this.y = y;
    this.sloth = sloth;
  }

  public int logic() {
    return 1 + y.logic();
  }

  @GET
  @Path("/lene")
  public String altEntrypoint() {
    log.infof("Implementari de MailService gasite: %s", toateImplementarile.size());
    if (sloth.isResolvable()) {   // Spring: try { ctx.getBean(..) } catch (NoSuchBeanDefinitionException)
      sloth.get().utila();
    }
    return "logic()=" + logic();
  }
}
