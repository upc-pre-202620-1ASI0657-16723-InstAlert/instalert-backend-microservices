package com.instalert_backend.communities.notifications;

import com.fasterxml.jackson.databind.JsonNode;
import com.instalert.chassis.ApplicationFailure;
import com.instalert_backend.communities.application.usecases.NotificationUseCases;
import com.instalert_backend.communities.domain.model.valueobjects.EmergencyNotice;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;

/** Compatibility facade: JSON is translated here, never in domain rules. */
@Service
public class CommunityNotifications {
  private final NotificationUseCases cases;

  public CommunityNotifications(NotificationUseCases cases) {
    this.cases = cases;
  }

  public List<Map<String, Object>> contacts(String me) {
    return cases.contacts(me);
  }

  public Map<String, Object> invite(String me, String target) {
    return cases.invite(me, target);
  }

  public void accept(String me, String id) {
    cases.accept(me, id);
  }

  public void reject(String me, String id) {
    cases.reject(me, id);
  }

  public void revoke(String me, String id) {
    cases.revoke(me, id);
  }

  public List<Map<String, Object>> inbox(String me, int page) {
    return cases.inbox(me, page);
  }

  public void read(String me, String id) {
    cases.read(me, id);
  }

  public boolean enabled(String me) {
    return cases.enabled(me);
  }

  public void preference(String me, boolean enabled) {
    cases.preference(me, enabled);
  }

  public void receive(String eventId, String type, JsonNode alert) {
    EmergencyNotice notice;
    try {
      notice =
          new EmergencyNotice(
              eventId,
              alert.path("id").asText(),
              alert.path("accountId").asText(),
              type,
              alert.path("status").asText(),
              type.equals("EmergencyAlertCreated")
                  ? Instant.parse(alert.path("createdAt").asText())
                  : Instant.EPOCH,
              alert.toString());
    } catch (IllegalArgumentException error) {
      throw new ApplicationFailure(ApplicationFailure.Kind.INVALID, "Invalid emergency event");
    }
    cases.receive(notice);
  }
}
