package com.instalert_backend.communities.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.communities.domain.model.aggregates.Community;
import com.instalert_backend.communities.domain.repositories.CommunityStore;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class CommunityQueries {
  private final CommunityStore store;

  public CommunityQueries(CommunityStore store) {
    this.store = store;
  }

  public Community raw(long id) {
    return store
        .find(id)
        .orElseThrow(() -> new ApplicationFailure(NOT_FOUND, "Community not found"));
  }

  public Map<String, Object> view(Actor actor, Community c) {
    return Map.of(
        "id",
        c.getId(),
        "name",
        c.getName(),
        "description",
        Objects.toString(c.getDescription(), ""),
        "isPrivate",
        c.isPrivate(),
        "ownerId",
        c.getOwnerId(),
        "member",
        store.member(c.getId(), actor.accountId()));
  }

  public Map<String, Object> get(Actor actor, long id) {
    var c = raw(id);
    c.requireReadable(actor, store.member(id, actor.accountId()));
    return view(actor, c);
  }

  public List<Map<String, Object>> list(Actor actor, int page, int size) {
    ApplicationFailure.require(
        page >= 0 && page <= 10000 && size >= 1 && size <= 100, INVALID, "Invalid community query");
    return store.visible(actor, page, size).stream().map(c -> view(actor, c)).toList();
  }

  public List<Map<String, Object>> support(Actor actor, long id, int page) {
    raw(id).requireMembership(actor, store.member(id, actor.accountId()));
    ApplicationFailure.require(page >= 0 && page <= 10000, INVALID, "Invalid support page");
    return store.supportRequests(id, page);
  }
}
