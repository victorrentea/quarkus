package victor.training.quarkus.e_rest;

/**
 * ZIUA 2: "o singura exceptie de business, cu un cod" — identic cu recomandarea din Spring.
 * Doar maparea la HTTP difera (vezi {@link RestExceptionMappers}).
 */
public class MyException extends RuntimeException {

  public enum ErrorCode {
    GENERAL, DUPLICATE_TRAINING_NAME, NOT_FOUND
  }

  private final ErrorCode code;
  private final Object[] params;

  public MyException(ErrorCode code, Object... params) {
    this.code = code;
    this.params = params;
  }

  public MyException(String message, Throwable cause, ErrorCode code, Object... params) {
    super(message, cause);
    this.code = code;
    this.params = params;
  }

  public ErrorCode getCode() { return code; }

  public Object[] getParams() { return params; }
}
