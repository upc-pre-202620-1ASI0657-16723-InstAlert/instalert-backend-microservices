package com.instalert.chassis;

import java.util.Objects;
import java.util.Set;

public record Actor(String accountId, long referenceId, Set<String> roles) {
  public Actor {
    Objects.requireNonNull(accountId);
    roles = Set.copyOf(roles);
  }
}
