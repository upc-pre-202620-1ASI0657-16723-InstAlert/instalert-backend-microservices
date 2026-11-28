package com.instalert_backend.communities.domain.model.valueobjects;

import static com.instalert.chassis.ApplicationFailure.Kind.INVALID;

import com.instalert.chassis.ApplicationFailure;
import java.time.Instant;

public record MonitoringPermission(
    String owner, String recipient, String scope, Instant expiresAt) {
  public void validateAt(Instant now) {
    ApplicationFailure.require(
        "EMERGENCY_STATUS".equals(scope)
            && expiresAt != null
            && expiresAt.isAfter(now)
            && !expiresAt.isAfter(now.plusSeconds(86400)),
        INVALID,
        "Invalid monitoring scope or expiry");
  }
}
