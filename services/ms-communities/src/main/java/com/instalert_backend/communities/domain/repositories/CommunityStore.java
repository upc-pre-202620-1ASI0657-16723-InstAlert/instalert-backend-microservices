package com.instalert_backend.communities.domain.repositories;

import com.instalert.chassis.Actor;
import com.instalert_backend.communities.domain.model.aggregates.Community;
import java.util.*;

public interface CommunityStore {
  Optional<Community> find(long id);

  Community insert(String name, String description, boolean hidden, Actor owner);

  List<Community> visible(Actor actor, int page, int size);

  boolean member(long community, String account);

  void join(long community, String account);

  void leave(long community, String account);

  void delete(long community);

  String support(long community, String account, String description);

  List<Map<String, Object>> supportRequests(long community, int page);

  Optional<String> supportOwner(long community, String request);

  void resolve(long community, String request);
}
