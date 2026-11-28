package com.instalert_backend.communities.domain.model.valueobjects;

import static com.instalert.chassis.ApplicationFailure.Kind.INVALID;

import com.instalert.chassis.ApplicationFailure;
import java.time.Instant;
import java.util.*;

public record EmergencyNotice(
    String eventId,
    String alertId,
    String owner,
    String type,
    String status,
    Instant createdAt,
    String payload) {
  public EmergencyNotice {
    UUID.fromString(eventId);
    UUID.fromString(alertId);
    UUID.fromString(owner);
    ApplicationFailure.require(
        Set.of("EmergencyAlertCreated", "EmergencyAlertCancelled").contains(type),
        INVALID,
        "Unknown emergency event");
    ApplicationFailure.require(
        (type.equals("EmergencyAlertCreated") ? "ACTIVE" : "CANCELLED").equals(status),
        INVALID,
        "Event and alert status differ");
  }

  public boolean creation() {
    return "EmergencyAlertCreated".equals(type);
  }
}
