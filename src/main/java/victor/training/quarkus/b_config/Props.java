package victor.training.quarkus.b_config;

import io.smallrye.config.ConfigMapping;
import io.smallrye.config.WithDefault;
import io.smallrye.config.WithName;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.net.URL;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * ZIUA 1: {@code @ConfigurationProperties} + {@code @Validated}.
 *
 * <h3>Spring</h3>
 * <pre>
 *   @Validated
 *   @ConfigurationProperties(prefix="props")
 *   public record Props(String env, @NotNull Integer gate, ...) {}
 *   + @EnableConfigurationProperties(Props.class) sau @ConfigurationPropertiesScan
 * </pre>
 *
 * <h3>Quarkus</h3>
 * <pre>
 *   @ConfigMapping(prefix="props")
 *   public interface Props { String env(); @NotNull Integer gate(); ... }
 * </pre>
 *
 * <h3>Diferentele care conteaza</h3>
 * <ol>
 *   <li><b>Interfata, nu clasa/record.</b> Quarkus genereaza implementarea la build.
 *       Nu ai nevoie de setteri, de constructor, de nimic. Nu exista @EnableConfigurationProperties —
 *       se inregistreaza singura.</li>
 *   <li><b>Imutabila prin constructie</b> — nu poti "din greseala" sa modifici configul in cod.</li>
 *   <li><b>Naming</b>: {@code welcomeMessage()} ↔ {@code props.welcome-message}, la fel ca in Spring
 *       (kebab-case). Cand vrei alt nume: {@code @WithName("...")}.</li>
 *   <li><b>Valori default</b>: {@code @WithDefault("...")} — in Spring dadeai valoare campului.
 *       Un {@code Optional<T>} = "poate lipsi".</li>
 *   <li><b>Validare</b>: aceleasi adnotari jakarta.validation, dar se aplica automat daca ai
 *       extensia hibernate-validator — nu-ti trebuie {@code @Validated}.
 *       ⭐ Si aici e fail-fast la pornire, exact ca in Spring.</li>
 *   <li>⚠️ <b>Nu poti pune {@code @PostConstruct}</b> pe un @ConfigMapping (e o interfata generata).
 *       Daca vrei sa printezi configul la pornire, o faci dintr-un observer de StartupEvent —
 *       vezi {@link ConfigDemo}.</li>
 *   <li>⚠️ Config-ul e citit de <b>SmallRye Config</b> (MicroProfile Config), nu de Environment.
 *       Ordinea surselor e data de "ordinal", nu de o lista hardcodata:
 *       <pre>
 *         400  System properties     (-Dprops.gate=5)
 *         300  Variabile de mediu    (PROPS_GATE=5)   ⚠️ regula de conversie: . si - devin _, uppercase
 *         295  fisierul .env din radacina proiectului (⭐ nu exista in Spring)
 *         260  config/application.properties (langa jar)
 *         250  application.properties din classpath
 *         100  META-INF/microprofile-config.properties
 *       </pre>
 *       Aceleasi 3 raspunsuri de la exercitiul din ziua 1 ({@code -D}, env var, profil) merg identic.</li>
 * </ol>
 */
@ConfigMapping(prefix = "props")
public interface Props {

  String env();

  @NotNull
  Integer gate();

  @NotBlank
  String welcomeMessage();

  List<URL> supportUrls();

  @Size(min = 1)
  Map<String, String> contactPhones();

  /** Sub-obiect: in Spring cereai @Valid ca sa se cascadeze validarea; aici e implicit. */
  Help help();

  /** Map de sub-obiecte, exact ca props.tenants.FR.* din Spring. */
  Map<TenantEnum, TenantConfig> tenants();

  enum TenantEnum {FR, RO}

  interface TenantConfig {
    @WithDefault("Hello!")   // Spring: valoare pusa direct pe camp
    String greeting();

    Duration lunch();
  }

  interface Help {
    @WithName("app-id")      // doar ca demo: numele default ar fi fost tot "app-id"
    Integer appId();

    Optional<String> file(); // Optional = "poate lipsi", fara @Nullable

    @Email
    String email();
  }

  /**
   * ⭐ Merge identic cu Spring: regula compozita, raportata ca orice alta eroare de validare,
   * si aplicata FAIL-FAST la pornire.
   * Incearca: seteaza props.env=prod si sterge props.contact-phones.FR => aplicatia refuza sa porneasca.
   */
  @AssertTrue(message = "In production, you must have at least 2 contact phones")
  default boolean isMinContactPhones() {
    return !"prod".equals(env()) || contactPhones().size() >= 2;
  }
}
