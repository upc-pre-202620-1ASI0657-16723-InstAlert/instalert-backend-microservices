package com.instalert_backend.communities.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.ApplicationFailure;
import com.instalert_backend.communities.domain.model.aggregates.TrustLink;
import com.instalert_backend.communities.domain.model.valueobjects.EmergencyNotice;
import com.instalert_backend.communities.domain.repositories.NotificationStore;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationUseCases {
  private final NotificationStore store;

  public NotificationUseCases(NotificationStore store) {
    this.store = store;
  }

  public List<Map<String, Object>> contacts(String me) {
    return store.contacts(me);
  }

  @Transactional
  public Map<String, Object> invite(String me, String target) {
    String pair = TrustLink.pair(me, target);
    var previous = store.pair(pair);
    if (previous.isPresent()) return previous.get();
    String id = UUID.randomUUID().toString();
    store.invite(id, pair, me, target);
    return Map.of("id", id, "status", "PENDING");
  }

  private TrustLink link(String id) {
    return store.link(id).orElseThrow(() -> new ApplicationFailure(NOT_FOUND, "Contact not found"));
  }

  @Transactional
  public void accept(String me, String id) {
    link(id).requireAccept(me);
    store.status(id, "ACCEPTED");
  }

  @Transactional
  public void reject(String me, String id) {
    var link =
        store
            .link(id)
            .orElseThrow(() -> new ApplicationFailure(CONFLICT, "Invitation cannot be rejected"));
    link.requireReject(me);
    store.status(id, "REJECTED");
  }

  @Transactional
  public void revoke(String me, String id) {
    link(id).requireRevoke(me);
    store.status(id, "REVOKED");
  }

  public List<Map<String, Object>> inbox(String me, int page) {
    ApplicationFailure.require(page >= 0 && page <= 10000, INVALID, "Invalid inbox page");
    return store.inbox(me, page);
  }

  @Transactional
  public void read(String me, String id) {
    ApplicationFailure.require(store.read(me, id), NOT_FOUND, "Notice not found");
  }

  public boolean enabled(String me) {
    return store.enabled(me);
  }

  @Transactional
  public void preference(String me, boolean enabled) {
    store.preference(me, enabled);
  }

  @Transactional
  public void receive(EmergencyNotice event) {
    if (store.processed(event.eventId())) return;
    store.processed(event);
    List<String> recipients;
    if (event.creation()) {
      recipients =
          store.acceptedBefore(event.owner(), event.createdAt()).stream()
              .filter(store::enabled)
              .distinct()
              .toList();
      for (String recipient : recipients) store.recipient(event.alertId(), recipient);
    } else recipients = store.recipients(event.alertId());
    for (String recipient : recipients) store.deliver(event, recipient);
  }
}
