package victor.training.quarkus.a_di;

import io.quarkus.arc.profile.IfBuildProfile;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Spring : @Service + @Profile("local")
 * Quarkus: @ApplicationScoped + @IfBuildProfile("local")
 * <p>
 * Ruleaza cu:  mvn quarkus:dev -Dquarkus.profile=local
 * <p>
 * === Tabela de conditionale (ZIUA 1 "@Profile" + ZIUA 2 "@ConditionalOn...") ===
 * Spring                                | Quarkus                          | cand se decide
 * --------------------------------------|----------------------------------|----------------
 * @Profile("x")                         | @IfBuildProfile("x")             | BUILD
 * @Profile("!x")                        | @UnlessBuildProfile("x")         | BUILD
 * @ConditionalOnProperty(...)           | @IfBuildProperty(name=, stringValue=) | BUILD
 * @ConditionalOnProperty(...) la runtime| @LookupIfProperty(...)           | RUNTIME (la injectie, via Instance<T>)
 * @ConditionalOnMissingBean             | @DefaultBean                     | BUILD
 * @ConditionalOnClass                   | (nu exista - o rezolva extensia) | BUILD
 * @Primary                              | @Alternative + @Priority(N)      | BUILD
 * <p>
 * ⚠️ @ConditionalOnProperty are matchIfMissing=false by default (corectura din ziua 2);
 * @IfBuildProperty are exact acelasi comportament: lipsa proprietatii => bean-ul NU se activeaza
 * (decat daca pui enableIfMissing=true).
 */
@ApplicationScoped
@IfBuildProfile("local")
public class MailServiceDummy implements MailService {

  private static final Logger log = Logger.getLogger(MailServiceDummy.class);

  public void sendEmail(String subject) {
    log.infof("MailServiceDummy: faking send of %s", subject);
  }
}
