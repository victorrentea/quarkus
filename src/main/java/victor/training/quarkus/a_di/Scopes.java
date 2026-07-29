package victor.training.quarkus.a_di;

import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import org.jboss.logging.Logger;

/**
 * ZIUA 2: {@code @Scope("prototype")} si "de ce nu tii stare in beanuri".
 *
 * <h3>⚠️ Capcana #1 la trecerea Spring → Quarkus</h3>
 * <pre>
 *   Spring : o clasa @Component fara alt scope  =>  SINGLETON
 *   CDI    : o clasa fara adnotare de scope     =>  @Dependent = un obiect NOU per punct de injectie
 * </pre>
 * Adica exact inversul default-ului cu care esti obisnuit. In Quarkus, o clasa "bean" fara
 * adnotare de scope declarata nici macar nu e considerata bean (nu e "bean defining annotation"),
 * deci de obicei primesti eroare de build — dar cand o adnotezi doar cu un qualifier, devine @Dependent.
 *
 * <h3>Tabela de scope-uri</h3>
 * <pre>
 *   Spring @Scope("singleton") (default) ≈ @ApplicationScoped  (lenes, cu client proxy)  ⭐
 *                                        sau @Singleton        (fara proxy, mai rapid)
 *   Spring @Scope("prototype")           = @Dependent
 *   Spring @RequestScope                 = @RequestScoped      (nativ, fara efort)
 *   Spring @SessionScope                 = @SessionScoped      (necesita quarkus-undertow)
 * </pre>
 */
@ApplicationScoped
public class Scopes {
  private static final Logger log = Logger.getLogger(Scopes.class);

  @Inject Counter c1;   // @Dependent => instanta proprie
  @Inject Counter c2;   // @Dependent => ALTA instanta
  @Inject SharedCounter s1;
  @Inject SharedCounter s2;
  @Inject ApplicationCounter a1;
  @Inject ApplicationCounter a2;
  @Inject Instance<ApplicationCounter> applicationCounter;
  @Inject Instance<PojoCounter> pojoCounter;

//  @EventListener(ApplicationStartingEvent)
  void onStart(@Observes StartupEvent ev) {
    c1.increment(); c1.increment();
    c2.increment();
    s1.increment(); s1.increment();
    s2.increment();
    a1.increment(); a1.increment();
    a2.increment();
    log.infof("@Dependent      => c1=%d, c2=%d   (instante diferite, ca @Scope(\"prototype\"))",
        c1.value(), c2.value());
    log.infof("@Singleton      => s1=%d, s2=%d   (aceeasi instanta, ca default-ul din Spring)",
        s1.value(), s2.value());
    log.infof("@ApplicationScoped => a1=%d, a2=%d   (aceeasi instanta contextuala, prin client proxy)",
        a1.value(), a2.value());
    if (applicationCounter.isResolvable()) {
      log.infof("Instance<ApplicationCounter>.get() => value=%d   (.get() doar dupa .isResolvable())",
          applicationCounter.get().value());
    }
    log.infof("POJO fara scope => bean CDI rezolvabil? %s   (nu: injectarea directa ar opri build-ul)",
        pojoCounter.isResolvable());
  }
}

@Dependent
class Counter {
  private int n;
  void increment() { n++; }
  int value() { return n; }
}

@Singleton
class SharedCounter {
  private int n;
  void increment() { n++; }
  int value() { return n; }
}

@ApplicationScoped
class ApplicationCounter {
  private int n;
  void increment() { n++; }
  int value() { return n; }
}

class PojoCounter {
  private int n;
  void increment() { n++; }
  int value() { return n; }
}
