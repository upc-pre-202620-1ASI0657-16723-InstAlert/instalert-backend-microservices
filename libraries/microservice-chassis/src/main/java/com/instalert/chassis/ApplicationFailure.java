package com.instalert.chassis;

/** Transport-independent application failure; HTTP mapping belongs to an adapter. */
public final class ApplicationFailure extends RuntimeException {
  public enum Kind {
    INVALID,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    UNAVAILABLE
  }

  private final Kind kind;

  public ApplicationFailure(Kind kind, String message) {
    super(message);
    this.kind = kind;
  }

  public Kind kind() {
    return kind;
  }

  public static void require(boolean condition, Kind kind, String message) {
    if (!condition) throw new ApplicationFailure(kind, message);
  }
}
