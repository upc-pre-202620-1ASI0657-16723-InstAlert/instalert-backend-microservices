package com.instalert.chassis;

public final class Policies {
  private Policies() {}

  public static Specification<Actor> owner(long reference) {
    return actor -> actor != null && actor.referenceId() == reference;
  }

  public static Specification<Actor> role(String role) {
    return actor -> actor != null && actor.roles().contains(role);
  }

  public static Specification<Actor> ownerOrAdmin(long reference) {
    return owner(reference).or(role("ROLE_ADMIN"));
  }
}
