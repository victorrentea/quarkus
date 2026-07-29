package victor.training.quarkus.a_di;

import jakarta.enterprise.context.ApplicationScoped;
import victor.training.quarkus.b_config.Props;

/**
 * ZIUA 1: ambiguitatea de beanuri.
 * <p>
 * Spring : NoUniqueBeanDefinitionException + @Qualifier("mailServiceDummy") sau @Primary
 * Quarkus: AmbiguousResolutionException — ⚠️ <b>la BUILD, nu la startup</b>: build-ul crapa,
 *          aplicatia nici nu apuca sa porneasca. Solutii:
 * <pre>
 *   a) @Named("mailServiceDummy") pe bean + @Named(..) la injectie  = string-based, ca in Spring
 *   b) qualifier propriu: @Qualifier @interface Loud {}   ⭐ type-safe, refactorabil — vezi {@link Loud}
 *   c) @Alternative + @Priority(1)                        = echivalentul lui @Primary
 *   d) profil / @IfBuildProperty pe implementare          ⭐ recomandarea lui Victor si aici:
 *      lasa MEDIUL sa aleaga, nu hardcoda implementarea in punctul de injectie
 * </pre>
 * Aici: {@link MailServiceImpl} si {@link MailServiceDummy} se exclud prin profil (d),
 * iar {@link MailServiceLoud} e scos din competitie cu un qualifier propriu (b).
 */
@ApplicationScoped
public class Y {
  private final MailService mailService;
  private final Props props;

  public Y(MailService mailService, Props props) {
    this.mailService = mailService;
    this.props = props;
  }

  public int logic() {
    mailService.sendEmail("Go to gate " + props.gate());
    return 1;
  }
}
