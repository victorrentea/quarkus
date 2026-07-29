package victor.training.quarkus.a_di;

import jakarta.enterprise.context.ApplicationScoped;

/** A treia implementare, izolata printr-un qualifier propriu ca sa nu creeze ambiguitate. */
@Loud
@ApplicationScoped
public class MailServiceLoud implements MailService {
  @Override
  public void sendEmail(String subject) {
    System.out.println("📣 " + subject.toUpperCase());
  }
}
