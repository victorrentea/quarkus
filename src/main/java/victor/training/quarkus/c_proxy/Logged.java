package victor.training.quarkus.c_proxy;

import jakarta.interceptor.InterceptorBinding;

import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * ZIUA 1: adnotarea proprie {@code @Logged}, pe care in Spring o prindeai cu un pointcut
 * {@code @annotation(victor...Logged)} intr-un {@code @Aspect}.
 * <p>
 * In Quarkus adnotarea E pointcut-ul: {@code @InterceptorBinding}.
 */
@InterceptorBinding
@Inherited
@Retention(RUNTIME)
@Target({TYPE, METHOD})
public @interface Logged {
}
