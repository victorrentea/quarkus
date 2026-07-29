package victor.training.quarkus.a_di;

import jakarta.inject.Qualifier;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Qualifier propriu — echivalentul type-safe al lui {@code @Qualifier("mailServiceLoud")} din Spring.
 * <p>
 * ⚠️ Atentie la numele adnotarii: {@code jakarta.inject.Qualifier} se pune pe DEFINITIA adnotarii tale
 * (e o meta-adnotare), pe cand {@code org.springframework.beans.factory.annotation.Qualifier}
 * se pune direct la punctul de injectie cu un string.
 * <p>
 * Foloseste-l: pe bean {@code @Loud class ...}, la injectie {@code @Inject @Loud MailService x;}
 */
@Qualifier
@Retention(RUNTIME)
@Target({TYPE, METHOD, FIELD, PARAMETER})
public @interface Loud {
}
