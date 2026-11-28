package com.instalert_backend.communities.domain.model.aggregates;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.ApplicationFailure;
import java.util.Set;

public record TrustLink(String id, String requester, String recipient, String status) {
  public void requireAccept(String actor) {
    ApplicationFailure.require(
        recipient.equals(actor), FORBIDDEN, "Only the invited account can accept");
    ApplicationFailure.require(
        Set.of("PENDING", "ACCEPTED").contains(status), CONFLICT, "Invitation cannot be accepted");
  }

  public void requireReject(String actor) {
    ApplicationFailure.require(
        recipient.equals(actor) && "PENDING".equals(status),
        CONFLICT,
        "Invitation cannot be rejected");
  }

  public void requireRevoke(String actor) {
    ApplicationFailure.require(
        requester.equals(actor) || recipient.equals(actor), NOT_FOUND, "Contact not found");
  }

  public static String pair(String requester, String recipient) {
    java.util.UUID.fromString(recipient);
    ApplicationFailure.require(
        !requester.equals(recipient),
        com.instalert.chassis.ApplicationFailure.Kind.INVALID,
        "Cannot invite own account");
    return requester.compareTo(recipient) < 0
        ? requester + ":" + recipient
        : recipient + ":" + requester;
  }
}
