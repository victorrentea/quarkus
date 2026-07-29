package victor.training.quarkus.c_proxy;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import org.jboss.logging.Logger;

/**
 * ZIUA 1-2: "ce e de fapt o adnotare" + capcana self-invocation.
 *
 * <h3>Cum arata proxy-ul in Quarkus</h3>
 * Spring genereaza subclasa <b>la runtime</b> cu CGLIB (de-asta vedeai "$$SpringCGLIB$$" in getClass()).
 * Quarkus o genereaza <b>la build</b>, cu Gizmo. Chiar poti sa le vezi:
 * <pre>
 *   unzip -l target/quarkus-app/quarkus/generated-bytecode.jar | grep Maths
 *   → Maths_Bean.class, Maths_ClientProxy.class, Maths_Subclass.class
 * </pre>
 * ⭐ Decompileaza-le in IntelliJ — e exact demo-ul "decorator scris de mana" din ziua 1,
 * doar ca il poti CITI, nu doar banui.
 * <p>
 * ⚠️ Sunt DOUA obiecte generate, cu roluri diferite:
 * <ul>
 *   <li><b>{@code _ClientProxy}</b> — asta ti se injecteaza. Nu tine stare; deleaga fiecare
 *       APEL DE METODA catre instanta contextuala. De-aia {@code @ApplicationScoped} e lenes,
 *       si de-aia dependintele circulare merg fara sa ceri nimic.</li>
 *   <li><b>{@code _Subclass}</b> — instanta REALA a bean-ului, care extinde clasa ta si
 *       suprascrie metodele interceptate. Aici ruleaza interceptorii.</li>
 * </ul>
 *
 * <h3>⚠️⚠️ DIFERENTA CEA MAI SURPRINZATOARE: self-invocation FUNCTIONEAZA in Quarkus</h3>
 * In Spring, proxy-ul e un obiect <b>separat</b> care deleaga catre o instanta curata a clasei tale.
 * Inauntrul acelei instante, {@code this} e obiectul gol de interceptori ⇒ {@code this.metoda()}
 * sare peste tot ({@code @Transactional}, {@code @Cacheable}, aspectul tau).
 * <p>
 * In Quarkus, instanta bean-ului <b>ESTE</b> {@code Maths_Subclass}, care suprascrie {@code sum()}.
 * Deci {@code this.sum()} face dispatch virtual catre metoda suprascrisa ⇒ <b>interceptorul RULEAZA</b>.
 * (Verificat: apelul {@code GET /maths/trap} produce o linie "→ Maths.sum" in log.)
 * <p>
 * ⇒ Capcana #1 din Spring <b>nu exista in Quarkus</b>: nu-ti mai trebuie self-injection,
 * nici "muta metoda in alt bean". Atentie insa la drumul invers: cod care merge in Quarkus
 * se rupe TACUT cand il portezi in Spring.
 *
 * <h3>Ce ramane la fel</h3>
 * <ol>
 *   <li>{@code private} / {@code static} — nu se pot suprascrie ⇒ interceptorul NU ruleaza</li>
 *   <li>{@code final} pe clasa sau metoda — la fel
 *       (⭐ Quarkus e mai bland: {@code quarkus.arc.transform-unproxyable-classes}, activ by default,
 *       sterge {@code final} la build ca sa poata face totusi proxy)</li>
 *   <li>obiect creat cu {@code new} — n-are niciun interceptor, in ambele frameworkuri</li>
 * </ol>
 * ⭐ Si diferenta de diagnostic: Spring <b>tace</b>. Quarkus iti da la BUILD eroare cand o clasa
 * nu poate fi proxy-ata ("Unproxyable bean type"), deci afli in 3 secunde, nu in productie.
 */
@Path("/maths")
@ApplicationScoped
public class Maths {
  private static final Logger log = Logger.getLogger(Maths.class);

  @GET
  @Path("/sum")
  @Logged                      // Spring: @Loged prins de @Around("@annotation(Loged)")
  public int sum(@QueryParam("a") int a, @QueryParam("b") int b) {
    return a + b;
  }

  /**
   * ⭐ In Spring, asta e capcana clasica: {@code sum(...)} apelat pe {@code this} sare peste proxy
   * si interceptorul NU ruleaza.
   * <p>
   * In Quarkus, ruleaza: {@code this} e chiar {@code Maths_Subclass}, care are {@code sum()}
   * suprascrisa. Cheama {@code GET /maths/trap} si uita-te in log — linia "→ Maths.sum" E acolo.
   * <p>
   * Ce ramane totusi rupt si aici: metode {@code private}, {@code static} sau {@code final},
   * si orice obiect creat cu {@code new}.
   */
  @GET
  @Path("/trap")
  public String selfInvocationTrap() {
    log.info("Apelez this.sum(2,3) — in Spring interceptorul ar fi sarit; aici NU:");
    int r = sum(2, 3);
    return "sum=" + r + " (uita-te in log: linia '→ Maths.sum' APARE, spre deosebire de Spring)";
  }

  /**
   * ⚠️ Aici chiar se rupe si in Quarkus: metoda privata nu poate fi suprascrisa.
   * <p>
   * ⭐⭐ DAR — si asta e diferenta de fond fata de Spring — Quarkus <b>refuza sa faca build</b>
   * daca pui {@code @Logged} pe o metoda privata:
   * <pre>
   *   @Logged will have no effect on method Maths.privateSum() because the method is private.
   * </pre>
   * In Spring, acelasi cod compileaza, porneste, si pur si simplu nu face nimic — afli in productie.
   * Ca sa putem pastra demo-ul, am pus {@code quarkus.arc.fail-on-intercepted-private-method=false}
   * in application.properties. ⚠️ Intr-un proiect real, lasa-l pe default (true).
   */
  @GET
  @Path("/trap-private")
  public String privateStillBypassed() {
    return "sum=" + privateSum(2, 3) + " (privata ⇒ interceptorul NU ruleaza, nici in Quarkus)";
  }

  @Logged
  private int privateSum(int a, int b) {
    return a + b;
  }
}
