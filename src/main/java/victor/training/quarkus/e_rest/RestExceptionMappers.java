package victor.training.quarkus.e_rest;

import jakarta.validation.ConstraintViolationException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Locale;
import java.util.MissingResourceException;
import java.util.NoSuchElementException;
import java.util.ResourceBundle;
import java.util.stream.Collectors;

/**
 * ZIUA 2: maparea centralizata a erorilor.
 *
 * <h3>Spring</h3>
 * <pre>
 *   @RestControllerAdvice
 *   class GlobalExceptionHandler {
 *     @ExceptionHandler(NoSuchElementException.class) @ResponseStatus(NOT_FOUND)
 *     public String onNotFound(...) { ... }
 *   }
 * </pre>
 *
 * <h3>Quarkus — doua variante</h3>
 * <ol>
 *   <li><b>{@code @ServerExceptionMapper}</b> (specific Quarkus REST) ⭐ — ce folosim aici.
 *       Metode intr-o clasa oarecare, cu semnatura libera: primesti exceptia, poti primi si
 *       {@code UriInfo}, {@code HttpHeaders}, {@code ContainerRequestContext}...
 *       E cel mai apropiat lucru de {@code @RestControllerAdvice}.</li>
 *   <li><b>{@code @Provider class X implements ExceptionMapper<T>}</b> (JAX-RS standard, portabil) —
 *       o clasa intreaga per tip de exceptie. Verbos, dar merge in orice implementare Jakarta REST.</li>
 * </ol>
 *
 * <h3>Diferente de retinut</h3>
 * <ul>
 *   <li>Regula ramane aceeasi: <b>nu prinde exceptii in resource ca sa intorci 404</b> — "este crima".
 *       Lasa exceptia sa zboare si mapeaz-o o singura data, aici.</li>
 *   <li>Selectia mapper-ului e tot pe "cel mai specific tip castiga", ca in Spring.</li>
 *   <li>⚠️ <b>Nu exista {@code MessageSource}</b>. Pentru mesaje i18n ai: {@code ResourceBundle}
 *       (ca mai jos, cel mai apropiat de {@code messages.properties}), sau
 *       {@code @MessageBundle}/{@code @Message} din Qute — type-safe, verificat la compilare.</li>
 *   <li>Quarkus intoarce oricum 400 + JSON structurat pentru violari de {@code @Valid},
 *       fara sa scrii nimic; mapper-ul de mai jos e doar ca sa controlezi formatul.</li>
 * </ul>
 */
public class RestExceptionMappers {
  private static final Logger log = Logger.getLogger(RestExceptionMappers.class);

  /** Spring: @ExceptionHandler(NoSuchElementException) + @ResponseStatus(NOT_FOUND) */
  @ServerExceptionMapper
  public RestResponse<String> onNotFound(NoSuchElementException e) {
    log.warn("404: " + e.getMessage());
    return RestResponse.status(Response.Status.NOT_FOUND, "Nu-i: " + e.getMessage());
  }

  /** Spring: @ExceptionHandler(MyException) + MessageSource.getMessage(code, params, locale) */
  @ServerExceptionMapper
  public RestResponse<String> onMyException(MyException e) {
    log.error("Business error: " + e.getCode(), e);
    return RestResponse.status(Response.Status.BAD_REQUEST, message(e, Locale.getDefault()));
  }

  /** Spring: @ExceptionHandler(MethodArgumentNotValidException) ⇒ toate erorile deodata. */
  @ServerExceptionMapper
  public RestResponse<String> onValidation(ConstraintViolationException e) {
    String response = e.getConstraintViolations().stream()
        .map(v -> v.getPropertyPath() + " " + v.getMessage())
        .collect(Collectors.joining(", \n"));
    log.warn("Validation failed: " + response);
    return RestResponse.status(Response.Status.BAD_REQUEST, response);
  }

  /**
   * Ultima plasa de siguranta. ⚠️ La fel ca in Spring: NU intoarce stack trace-ul clientului —
   * scurgi versiuni de framework/JDK. Intoarce un ID de corelare si logheaza restul.
   * <p>
   * ⚠️ CAPCANA (verificata, si identica in Spring cu {@code @ExceptionHandler(Exception.class)}):
   * un handler pe {@code Exception} inghite si erorile <b>frameworkului</b> — inclusiv
   * {@link jakarta.ws.rs.NotFoundException} pentru o ruta inexistenta. Rezultatul:
   * orice URL gresit, inclusiv {@code /q/health}, intoarce <b>500</b> in loc de 404.
   * De aceea lasam {@code WebApplicationException} sa treaca mai departe cu statusul ei.
   */
  @ServerExceptionMapper
  public RestResponse<String> onAnyOtherException(Exception e) {
    if (e instanceof WebApplicationException wae) {
      return RestResponse.status(wae.getResponse().getStatusInfo(), wae.getMessage());
    }
    String uid = java.util.UUID.randomUUID().toString();
    log.errorf(e, "Unexpected error [%s]", uid);
    return RestResponse.status(Response.Status.INTERNAL_SERVER_ERROR,
        "Eroare interna. Correlation UID: " + uid);
  }

  /** Cel mai apropiat echivalent al lui MessageSource + messages.properties. */
  private String message(MyException e, Locale locale) {
    try {
      String template = ResourceBundle.getBundle("messages", locale).getString(e.getCode().name());
      return template.formatted(e.getParams());
    } catch (MissingResourceException ex) {
      return e.getCode().name();
    }
  }
}
