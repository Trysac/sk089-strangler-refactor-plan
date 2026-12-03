package io.github.trysac.strangler_refactor_plan;

/** Base error of this library; {@link #code()} is a stable machine-readable identifier. */
public final class StranglerException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final String code;

  /**
   * Creates the error.
   *
   * @param code stable machine-readable code such as {@code usage}, {@code limit} or {@code io}
   * @param message human-readable message without secrets
   */
  public StranglerException(String code, String message) {
    super(message);
    this.code = code;
  }

  /**
   * Returns the stable error code.
   *
   * @return the code
   */
  public String code() {
    return code;
  }
}
