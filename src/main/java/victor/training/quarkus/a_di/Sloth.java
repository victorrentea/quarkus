package victor.training.quarkus.a_di;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * ZIUA 2: demo-ul cu @Lazy.
 * <p>
 * In Spring a trebuit @Lazy ca sa amanam construirea (si am vazut si teapa: A(lazy)→B(lazy)→C(eager)
 * anuleaza tot castigul).
 * <p>
 * In Quarkus <b>nu exista @Lazy pentru ca lenea e default-ul</b>: un bean @ApplicationScoped
 * se instantiaza la PRIMUL APEL DE METODA, nu la injectie — pentru ca ce se injecteaza e un
 * <i>client proxy</i>, nu instanta.
 * <p>
 * Inversul se cere explicit:
 * <pre>
 *   @Startup            = instantiaza-l la pornire (Spring: comportamentul default)
 *   @Singleton          = fara client proxy => se creeaza la injectie, nu la primul apel
 *   @Observes StartupEvent = ruleaza cod la pornire (Spring: CommandLineRunner / ApplicationReadyEvent)
 * </pre>
 * ⚠️ Consecinta: in Quarkus un bean nefolosit <b>nici macar nu ajunge in aplicatie</b>
 * (ArC face "unused bean removal" la build). Daca il cauti doar programatic, marcheaza-l @Unremovable.
 */
@ApplicationScoped
public class Sloth {
  private static final Logger log = Logger.getLogger(Sloth.class);

  @PostConstruct  // aceeasi adnotare ca in Spring (jakarta.annotation)
  void init() {
    log.info("🦥 Sloth s-a trezit — abia la primul apel de metoda, nu la pornire");
  }

  public void utila() {
    log.info("🦥 ...zzz");
  }
}
