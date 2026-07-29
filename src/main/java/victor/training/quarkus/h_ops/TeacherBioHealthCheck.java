package victor.training.quarkus.h_ops;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;
import org.jboss.logging.Logger;

/**
 * ZIUA 2: Actuator.
 * <pre>
 *   Spring Boot Actuator                     | Quarkus
 *   -----------------------------------------|-----------------------------------------------------
 *   /actuator/health                         | /q/health
 *   /actuator/health/liveness                | /q/health/live      (+ @Liveness pe check)
 *   /actuator/health/readiness               | /q/health/ready     (+ @Readiness pe check)
 *   (nu are echivalent standard)             | /q/health/started   (+ @Startup)
 *   /actuator/prometheus                     | /q/metrics
 *   /actuator/info, /env, /beans, /mappings  | /q/dev-ui  (doar in dev, dar mult mai bogat) ⭐
 *   implements HealthIndicator { Health health() } | implements HealthCheck { HealthCheckResponse call() }
 *   management.endpoints.web.exposure.include=*    | (nimic — sunt expuse implicit sub /q)
 *   management.server.port=9090              | quarkus.management.enabled=true + quarkus.management.port
 * </pre>
 * ⚠️ Prefixul e {@code /q/}, nu {@code /actuator/} — schimba probe-urile din Kubernetes la migrare.
 * ⭐ Diferenta de fond: in Spring expui manual endpointurile de management si le securizezi;
 * in Quarkus poti muta tot ce e sub {@code /q} pe alt <b>port</b> (management interface),
 * deci nu mai risti sa expui /env pe internet.
 * <p>
 * ⭐ In plus, extensiile isi adauga singure health check-uri: datasource, rest-client, kafka etc.
 * ({@code quarkus.datasource.health.enabled}) — echivalentul auto-configurarii din Actuator.
 */
@Readiness
@ApplicationScoped
public class TeacherBioHealthCheck implements HealthCheck {
  private static final Logger log = Logger.getLogger(TeacherBioHealthCheck.class);

  @Override
  public HealthCheckResponse call() {
    try {
      // aici ai chema serviciul remote (ex: prin @RestClient) si i-ai verifica /q/health
      return HealthCheckResponse.named("teacher-bio-service").up().build();
    } catch (RuntimeException e) {
      log.error("Health check failed", e);
      return HealthCheckResponse.named("teacher-bio-service")
          .down()
          .withData("error", String.valueOf(e))
          .build();
    }
  }
}
