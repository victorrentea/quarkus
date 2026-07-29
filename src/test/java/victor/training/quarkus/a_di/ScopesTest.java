package victor.training.quarkus.a_di;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class ScopesTest {

  @Inject ApplicationCounter a1;
  @Inject ApplicationCounter a2;
  @Inject Instance<ApplicationCounter> applicationCounter;
  @Inject Instance<PojoCounter> pojoCounter;

  @Test
  void applicationScopedEsteAceeasiInstantaIarPojoSimpluNuEsteBean() {
    int initial = a1.value();

    a1.increment(); a1.increment();
    a2.increment();

    assertThat(a1.value()).isEqualTo(initial + 3);
    assertThat(a2.value()).isEqualTo(initial + 3);
    assertThat(applicationCounter.isResolvable()).isTrue();
    assertThat(applicationCounter.get().value()).isEqualTo(initial + 3);
    assertThat(pojoCounter.isResolvable()).isFalse();
  }
}
