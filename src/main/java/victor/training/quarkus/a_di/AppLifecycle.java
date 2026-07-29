package victor.training.quarkus.a_di;

import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.jboss.logging.Logger;
import victor.training.quarkus.b_config.Props;

/**
 * ZIUA 1: "cod care ruleaza la pornire".
 * <pre>
 *   Spring                                   | Quarkus
 *   -----------------------------------------|------------------------------------------
 *   implements CommandLineRunner             | void onStart(@Observes StartupEvent ev)
 *   @EventListener(ApplicationReadyEvent)    | void onStart(@Observes StartupEvent ev)
 *   @EventListener(ContextClosedEvent)       | void onStop(@Observes ShutdownEvent ev)
 *   @PostConstruct                           | @PostConstruct  (identic)
 *   public static void main + SpringApplication.run | @QuarkusMain + QuarkusApplication (optional!)
 * </pre>
 * ⚠️ <b>Nu exista clasa main obligatorie.</b> Nu ai nevoie de nimic gen {@code @SpringBootApplication}:
 * plugin-ul Maven genereaza el entrypoint-ul. Scrii o clasa {@code @QuarkusMain} doar daca vrei
 * sa faci ceva inainte de pornire, sau daca vrei o aplicatie CLI care se termina.
 * <p>
 * ⚠️ Evenimentele custom din Spring ({@code ApplicationEventPublisher.publishEvent}) au echivalent 1:1
 * in CDI: {@code Event<T>.fire(...)} + {@code void on(@Observes T e)}, si in plus
 * {@code @ObservesAsync} + prioritati cu {@code @Priority} — mai bogat decat in Spring.
 */
@ApplicationScoped
public class AppLifecycle {
  private static final Logger log = Logger.getLogger(AppLifecycle.class);

  private final X x;
  private final Props props;

  public AppLifecycle(X x, Props props) {
    this.x = x;
    this.props = props;
  }

  void onStart(@Observes StartupEvent ev) {
    log.info("App started OK 🎉");
    log.infof("props.env=%s, welcomeMessage=%s", props.env(), props.welcomeMessage());
    log.infof("x.logic() = %s", x.logic());
  }

  void onStop(@Observes ShutdownEvent ev) {
    log.info("Bye 👋");
  }
}
