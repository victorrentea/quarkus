package victor.training.quarkus.c_proxy;

import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import org.jboss.logging.Logger;

import java.util.Arrays;

/**
 * ZIUA 1: aspectul propriu.
 *
 * <h3>Spring</h3>
 * <pre>
 *   @Aspect @Component
 *   public class LogAspect {
 *     @Around("@annotation(victor...Logged)")
 *     public Object log(ProceedingJoinPoint pjp) throws Throwable {
 *        ... pjp.proceed() ...
 *     }
 *   }
 * </pre>
 *
 * <h3>Quarkus (CDI interceptors — standard Jakarta EE, nu AspectJ)</h3>
 * <pre>
 *   @Logged @Interceptor @Priority(...)
 *   public class LoggedInterceptor {
 *     @AroundInvoke Object log(InvocationContext ctx) throws Exception { ... ctx.proceed() ... }
 *   }
 * </pre>
 *
 * <h3>Diferentele</h3>
 * <ul>
 *   <li>⚠️ <b>NU EXISTA pointcut expressions.</b> Nimic de genul
 *       {@code execution(* victor.training..*Service.*(..))} sau {@code within(@Service *)}.
 *       Singurul mod de a lega un interceptor de o metoda e sa <b>pui adnotarea</b> pe metoda/clasa.
 *       ⭐ Deci "DANGER ZONE {@code execution(* *.*(..))}" din ziua 1 pur si simplu nu se poate scrie —
 *       ceea ce e si o limitare, si o protectie. Recomandarea lui Victor (adnotare proprie +
 *       pointcut pe @annotation) e, in Quarkus, singura varianta.</li>
 *   <li>Daca chiar vrei sa adnotezi in masa fara sa atingi codul: {@code @AnnotationsTransformer}
 *       intr-o extensie proprie (build step), sau {@code quarkus.arc.transform-unproxyable-classes}.</li>
 *   <li>{@code ProceedingJoinPoint} → {@code InvocationContext}: {@code ctx.getMethod()},
 *       {@code ctx.getParameters()}, {@code ctx.getTarget()}, {@code ctx.proceed()}.</li>
 *   <li>Ordinea: {@code @Order} → {@code @Priority} (numar mai MIC = mai aproape de apelant).</li>
 *   <li>{@code @Around/@Before/@After/@AfterThrowing} → {@code @AroundInvoke} (+ {@code @AroundConstruct},
 *       {@code @PostConstruct}, {@code @PreDestroy}). Nu ai advice-uri separate: faci try/finally.</li>
 * </ul>
 */
@Logged
@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
public class LoggedInterceptor {
  private static final Logger log = Logger.getLogger(LoggedInterceptor.class);

  @AroundInvoke
  Object log(InvocationContext ctx) throws Exception {
    String signature = ctx.getMethod().getDeclaringClass().getSimpleName()
                       + "." + ctx.getMethod().getName();
    log.infof("→ %s(%s)", signature, Arrays.toString(ctx.getParameters()));
    long t0 = System.currentTimeMillis();
    try {
      Object result = ctx.proceed();
      log.infof("← %s returned %s in %d ms", signature, result, System.currentTimeMillis() - t0);
      return result;
    } catch (Exception e) {
      log.errorf("💥 %s threw %s after %d ms", signature, e, System.currentTimeMillis() - t0);
      throw e;
    }
  }
}
