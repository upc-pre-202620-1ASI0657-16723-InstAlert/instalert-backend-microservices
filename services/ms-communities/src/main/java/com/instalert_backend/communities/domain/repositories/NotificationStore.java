package com.instalert_backend.communities.domain.repositories;

import com.instalert_backend.communities.domain.model.aggregates.TrustLink;
import com.instalert_backend.communities.domain.model.valueobjects.EmergencyNotice;
import java.time.Instant;
import java.util.*;

public interface NotificationStore {
  List<Map<String, Object>> contacts(String me);

  Optional<Map<String, Object>> pair(String key);

  Optional<TrustLink> link(String id);

  void invite(String id, String pair, String requester, String recipient);

  void status(String id, String status);

  List<Map<String, Object>> inbox(String me, int page);

  boolean read(String me, String id);

  boolean enabled(String me);

  void preference(String me, boolean enabled);

  boolean processed(String event);

  void processed(EmergencyNotice notice);

  List<String> acceptedBefore(String owner, Instant at);

  void recipient(String alert, String recipient);

  List<String> recipients(String alert);

  void deliver(EmergencyNotice notice, String recipient);
}
