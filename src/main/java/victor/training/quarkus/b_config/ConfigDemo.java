package victor.training.quarkus.b_config;

import io.quarkus.runtime.StartupEvent;
import io.smallrye.config.SmallRyeConfig;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.util.Optional;

/**
 * ZIUA 1: {@code @Value} si citirea configului "cu mana".
 * <pre>
 *   Spring                                        | Quarkus
 *   ----------------------------------------------|--------------------------------------------------
 *   @Value("${props.gate}") Integer gate;         | @ConfigProperty(name="props.gate") Integer gate;
 *   @Value("${x:default}")                        | @ConfigProperty(name="x", defaultValue="default")
 *   @Value("${x:#{null}}") + @Nullable            | Optional&lt;String&gt;  ⭐ mai curat
 *   Environment env; env.getProperty("x")         | Config config; config.getValue("x", String.class)
 *   @Value("#{ SpEL }")                           | ❌ NU EXISTA SpEL. Deloc. Nici in @Cacheable, nici in securitate.
 *   @RefreshScope (Spring Cloud Config)           | config-ul e citit la runtime, dar bean-urile nu se re-creeaza
 * </pre>
 * ⚠️ Absenta SpEL e una din diferentele care se simt cel mai des in practica: in Quarkus
 * n-ai {@code @PreAuthorize("hasRole('X') and #id == principal.id")}, n-ai {@code @Cacheable(key="#a.id")}.
 * Ce ramane: cod Java (interceptori, @CacheKey pe parametru) si interpolare simpla {@code ${alta.prop}}.
 */
@Path("/config")
@ApplicationScoped
public class ConfigDemo {
  private static final Logger log = Logger.getLogger(ConfigDemo.class);

  /** = @Value("${props.gate}") */
  @ConfigProperty(name = "props.gate")
  Integer gate;

  /** = @Value("${dynamic.prop:yellow}") */
  @ConfigProperty(name = "dynamic.prop", defaultValue = "yellow")
  String dynamicProp;

  /** = camp optional; in Spring aveai nevoie de "${x:}" + verificare de string gol */
  @ConfigProperty(name = "feature.flags")
  Optional<String> featureFlags;

  /** = Environment, pentru citiri programatice */
  @Inject
  Config config;

  @Inject
  Props props;

  void printAtStartup(@Observes StartupEvent ev) {
    // Spring: @PostConstruct pe record-ul de Props. Aici: un observer, ca @ConfigMapping e o interfata.
    log.infof("Props: env=%s gate=%s tenants=%s", props.env(), props.gate(), props.tenants());
    log.infof("Profiluri active: %s", config.unwrap(SmallRyeConfig.class).getProfiles());
  }

  @GET
  public String show() {
    return "gate=%s dynamic=%s flags=%s".formatted(gate, dynamicProp, featureFlags.orElse("<none>"));
  }
}
