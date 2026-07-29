package victor.training.quarkus.g_async;

import io.micrometer.core.annotation.Timed;
import io.quarkus.vertx.ConsumeEvent;
import io.vertx.mutiny.core.eventbus.EventBus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.context.ManagedExecutor;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;
import victor.training.quarkus.g_async.drinks.Beer;
import victor.training.quarkus.g_async.drinks.Vodka;

/**
 * ZIUA 2: {@code @Async}, "cea mai periculoasa adnotare".
 *
 * <h3>⚠️ In Quarkus NU EXISTA {@code @Async}.</h3>
 * Si nici {@code @EnableAsync}, nici {@code ThreadPoolTaskExecutor}, nici {@code TaskDecorator}.
 * Ce ai in loc, in ordinea in care le-ai folosi:
 * <pre>
 *   1. ManagedExecutor           - cel mai apropiat de un ThreadPoolTaskExecutor ⭐
 *                                  DAR: propaga contextul (trace id, MDC, security, tx) BY DEFAULT
 *   2. EventBus + @ConsumeEvent  - fire-and-forget idiomatic Quarkus (Vert.x), decuplat, testabil
 *   3. @RunOnVirtualThread       - "da-mi un thread virtual pentru metoda asta de endpoint"
 *   4. Uni/Multi (Mutiny)        - programare reactiva, cand chiar ai nevoie de non-blocking
 *   5. @Asynchronous (MP Fault Tolerance) + @Retry/@Timeout/@Fallback/@CircuitBreaker
 * </pre>
 *
 * <h3>Ce se pastreaza identic (deci lectiile de ieri raman valabile)</h3>
 * <ul>
 *   <li>exceptia din thread-ul secundar <b>tot dispare</b> daca nu te uiti la Future/CompletionStage;
 *       fire-and-forget e doar pentru ce e tolerabil sa esueze</li>
 *   <li>{@code CompletableFuture.supplyAsync(...)} <b>fara executor</b> foloseste tot
 *       {@code ForkJoinPool.commonPool} (nCPU-1 threaduri, partajat cu parallelStream) —
 *       aceeasi greseala, acelasi pret. Regula "niciodata un {@code *Async(...)} fara executor"
 *       ramane neschimbata.</li>
 *   <li>{@code .get()}/{@code .join()} <b>blocheaza</b> thread-ul de request: castigi latenta, nu threaduri</li>
 *   <li>pool saturat ⇒ coada ⇒ nu mai raspunde nici liveness probe ⇒ Kubernetes restarteaza podul</li>
 * </ul>
 *
 * <h3>⭐ Ce e MAI BINE in Quarkus</h3>
 * <ol>
 *   <li><b>Context propagation e ON by default</b> pe {@code ManagedExecutor}. In Spring a trebuit
 *       {@code executor.setTaskDecorator(ContextSnapshot::wrap)} (si NEAPARAT inainte de
 *       {@code initialize()}) ca sa nu pierzi trace id-ul. Aici nu ai ce sa uiti.</li>
 *   <li><b>Un singur worker pool</b>, tunat din {@code quarkus.thread-pool.*}, cu metrici gata expuse —
 *       in loc de "cate un {@code @Bean} de executor per echipa, fiecare cu alt default".</li>
 *   <li>Threaduri virtuale la nivel de adnotare: {@code @RunOnVirtualThread}.</li>
 * </ol>
 */
@ApplicationScoped
@Timed   // ⭐ EXACT aceeasi adnotare Micrometer ca in Spring
public class DrinksClient {
  private static final Logger log = Logger.getLogger(DrinksClient.class);

  @Inject
  @RestClient
  DrinksApiClient drinksApi;

  @Inject
  EventBus eventBus;

  public Beer pourBeer() {
    log.debug("Calling GET Beer...");
    return drinksApi.getBeer("blond");
  }

  public Vodka pourVodka() {
    log.debug("Calling GET Vodka...");
    return drinksApi.getVodka();
  }

  /**
   * Fire-and-forget, varianta idiomatica Quarkus: pui un mesaj pe event bus si pleci.
   * Spring: {@code @Async void sendNotification(...)}.
   * <p>
   * ⭐ Avantaj fata de {@code @Async}: emitentul nu mai depinde de destinatar (nici macar la compilare),
   * iar handler-ul se testeaza singur. Dezavantaj: e un mecanism in plus de invatat.
   */
  public void sendNotification(String email) {
    eventBus.send("notifications", email);   // send = 1 consumator; publish = toti
  }

  /**
   * Handler-ul. {@code @Blocking} e important: metodele de pe event bus ruleaza pe event loop-ul
   * Vert.x; daca faci ceva lent (I/O, sleep) fara {@code @Blocking}, blochezi event loop-ul —
   * echivalentul Quarkus al "ai blocat thread-ul de Tomcat".
   */
  @ConsumeEvent(value = "notifications", blocking = true)
  void onNotification(String email) {
    log.debugf("Sending notification (takes time and might fail) %s...", email);
    Sleep.millis(500);
    if (Math.random() < 0.5) {
      // ⚠️ IDENTIC cu Spring: exceptia sare in background, userul n-o vede niciodata
      throw new RuntimeException("Email server down💥");
    }
    log.debug("Notification sent!");
  }

  /** Varianta "clasica", 1:1 cu ce ai in Spring, dar cu context propagation gratuit. */
  public void sendNotificationWithExecutor(ManagedExecutor executor, String email) {
    executor.runAsync(() -> {
      log.debugf("Sending notification to %s (trace id-ul e inca aici)", email);
      Sleep.millis(500);
    });
  }
}
