package victor.training.quarkus.a_di;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Clock;
import java.time.ZoneId;

/**
 * ZIUA 1: {@code @Configuration + @Bean} pentru clase pe care nu le poti adnota (din librarii terte).
 * <p>
 * Spring : {@code @Configuration class MyConfig { @Bean Clock clock() {...} }}
 * Quarkus: {@code class Beans { @Produces @ApplicationScoped Clock clock() {...} }}
 *
 * <h3>Diferente</h3>
 * <ul>
 *   <li>Nu exista {@code @Configuration}: orice clasa poate avea metode {@code @Produces}
 *       (metodele producer statice merg si intr-o clasa care nu e bean).</li>
 *   <li>Nu exista {@code @ComponentScan} / {@code @Import}: <b>Quarkus nu scaneaza pachete</b>.
 *       Indexeaza cu <b>Jandex</b>, la build, TOT modulul aplicatiei — indiferent de pachet.
 *       Deci "am pus configul intr-un pachet frate si nu s-a incarcat" nu se poate intampla.
 *       ⚠️ In schimb, clasele dintr-un <b>JAR extern</b> NU sunt vazute decat daca acel jar are
 *       index Jandex ({@code jandex-maven-plugin}), un {@code META-INF/beans.xml}, sau il declari
 *       cu {@code quarkus.index-dependency.<nume>.group-id/artifact-id} in application.properties.</li>
 *   <li>{@code @DefaultBean} = {@code @ConditionalOnMissingBean}: "asta e implicit, dar daca
 *       aplicatia declara alt bean de acelasi tip, al ei castiga". E mecanismul cu care
 *       extensiile Quarkus fac ce face auto-configuration in Boot.</li>
 *   <li>Curatenia la shutdown: {@code @PreDestroy} (ca in Spring) sau o metoda {@code @Disposes}.</li>
 * </ul>
 */
public class Beans {

  @Produces
  @ApplicationScoped
  @DefaultBean   // Spring: @ConditionalOnMissingBean
  Clock clock(@ConfigProperty(name = "app.timezone", defaultValue = "Europe/Bucharest") String tz) {
    return Clock.system(ZoneId.of(tz));
  }

  /** Rar folosit, dar util: "cum inchid resursa produsa mai sus". Spring: @Bean(destroyMethod=..). */
  void closeClock(@Disposes Clock clock) {
    // nothing to close for a Clock - just showing the hook
  }
}
