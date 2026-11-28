package com.instalert_backend.communities.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.communities.domain.repositories.CommunityStore;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CommunityCommands {
  private final CommunityStore store;
  private final CommunityQueries queries;

  public CommunityCommands(CommunityStore store, CommunityQueries queries) {
    this.store = store;
    this.queries = queries;
  }

  @Transactional
  public Map<String, Object> create(
      Actor actor, String name, String description, boolean hidden, Long claimedOwner) {
    ApplicationFailure.require(
        claimedOwner == null || Policies.owner(claimedOwner).isSatisfiedBy(actor),
        FORBIDDEN,
        "Invalid community owner");
    ApplicationFailure.require(
        name != null
            && !name.isBlank()
            && name.length() <= 100
            && (description == null || description.length() <= 255),
        INVALID,
        "Invalid community fields");
    return queries.view(actor, store.insert(name, description, hidden, actor));
  }

  @Transactional
  public void delete(Actor actor, long id) {
    ApplicationFailure.require(queries.raw(id).ownedBy(actor), FORBIDDEN, "Not community owner");
    store.delete(id);
  }

  @Transactional
  public void join(Actor actor, long id) {
    queries.raw(id).requireJoin(actor);
    store.join(id, actor.accountId());
  }

  @Transactional
  public void leave(Actor actor, long id) {
    queries.raw(id).requireLeave(actor);
    store.leave(id, actor.accountId());
  }

  @Transactional
  public Map<String, String> support(Actor actor, long id, String description) {
    queries.raw(id).requireMembership(actor, store.member(id, actor.accountId()));
    ApplicationFailure.require(
        description != null && !description.isBlank() && description.length() <= 1000,
        INVALID,
        "Invalid support description");
    return Map.of("id", store.support(id, actor.accountId(), description), "status", "ACTIVE");
  }

  @Transactional
  public void resolve(Actor actor, long id, String request) {
    var c = queries.raw(id);
    c.requireMembership(actor, store.member(id, actor.accountId()));
    var owner =
        store
            .supportOwner(id, request)
            .orElseThrow(() -> new ApplicationFailure(NOT_FOUND, "Request not found"));
    ApplicationFailure.require(
        c.ownedBy(actor) || owner.equals(actor.accountId()), FORBIDDEN, "Not request owner");
    store.resolve(id, request);
  }
}
