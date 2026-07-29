package victor.training.quarkus.a_di;

import io.quarkus.arc.profile.UnlessBuildProfile;
import jakarta.enterprise.context.ApplicationScoped;
import org.jboss.logging.Logger;

/**
 * Spring : @Service + @Profile("!local")
 * Quarkus: @ApplicationScoped + @UnlessBuildProfile("local")
 * <p>
 * ⚠️ DIFERENTA MARE: "Build" din numele adnotarii nu e decorativ.
 * Spring alege bean-ul la PORNIREA aplicatiei (runtime) => acelasi jar merge cu -Dspring.profiles.active=local.
 * Quarkus alege bean-ul la BUILD => bean-ul respins nici macar nu ajunge in artefact.
 * Deci NU poti schimba implementarea cu un flag la pornirea jar-ului deja construit.
 * <p>
 * Daca vrei decizie la RUNTIME (ca in Spring), foloseste @LookupIfProperty — vezi {@link MailServiceDummy}.
 */
@ApplicationScoped
@UnlessBuildProfile("local")
public class MailServiceImpl implements MailService {

  private static final Logger log = Logger.getLogger(MailServiceImpl.class);

  public void sendEmail(String body) {
    log.infof("MailServiceImpl: sending email (pretend) to victor@victorrentea.ro: %s", body);
  }
}
