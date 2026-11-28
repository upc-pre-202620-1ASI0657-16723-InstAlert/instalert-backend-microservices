package com.instalert_backend.communities.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.communities.application.ports.EmergencyStateClient;
import com.instalert_backend.communities.domain.model.valueobjects.MonitoringPermission;
import com.instalert_backend.communities.domain.repositories.MonitoringStore;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MonitoringUseCases {
  private final MonitoringStore store;
  private final EmergencyStateClient emergencies;

  public MonitoringUseCases(MonitoringStore store, EmergencyStateClient emergencies) {
    this.store = store;
    this.emergencies = emergencies;
  }

  public Object grants(Actor actor) {
    return store.grants(actor.accountId());
  }

  @Transactional
  public Object grant(Actor actor, String target, String scope, Instant expires) {
    ApplicationFailure.require(
        store.accepted(actor.accountId(), target), FORBIDDEN, "Accepted contact required");
    var permission = new MonitoringPermission(actor.accountId(), target, scope, expires);
    permission.validateAt(Instant.now());
    return Map.of("id", store.grant(permission), "expiresAt", expires);
  }

  @Transactional
  public void revoke(Actor actor, String id) {
    ApplicationFailure.require(store.revoke(actor.accountId(), id), NOT_FOUND, "Grant not found");
  }

  public Object monitor(Actor actor, String owner) {
    ApplicationFailure.require(
        store.accepted(owner, actor.accountId())
            && store.permitted(owner, actor.accountId(), Instant.now()),
        FORBIDDEN,
        "Explicit monitoring consent required");
    return emergencies.activeAlerts(owner);
  }
}
