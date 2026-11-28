package com.instalert_backend.communities.infrastructure.persistence.jdbc;

import com.instalert.chassis.Actor;
import com.instalert_backend.communities.domain.model.aggregates.Community;
import com.instalert_backend.communities.domain.repositories.CommunityStore;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcCommunityStore implements CommunityStore {
  private final JdbcTemplate db;

  public JdbcCommunityStore(JdbcTemplate db) {
    this.db = db;
  }

  private static final RowMapper<Community> MAPPER =
      (r, n) ->
          new Community(
              r.getLong("id"),
              r.getString("name"),
              r.getString("description"),
              r.getBoolean("is_private"),
              r.getLong("owner_id"));

  public Optional<Community> find(long id) {
    return db.query("SELECT * FROM communities WHERE id=?", MAPPER, id).stream().findFirst();
  }

  public boolean member(long id, String account) {
    return db.queryForObject(
            "SELECT COUNT(*) FROM community_memberships WHERE community_id=? AND account_id=?",
            Integer.class,
            id,
            account)
        > 0;
  }

  public Community insert(String name, String description, boolean hidden, Actor owner) {
    var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
    Object[] values = {name, description, hidden, owner.referenceId()};
    db.update(
        c -> {
          var s =
              c.prepareStatement(
                  "INSERT INTO"
                      + " communities(created_at,updated_at,name,description,is_private,owner_id)"
                      + " VALUES(CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,?,?,?,?)",
                  new String[] {"id"});
          for (int i = 0; i < values.length; i++) s.setObject(i + 1, values[i]);
          return s;
        },
        keys);
    long id = keys.getKey().longValue();
    join(id, owner.accountId());
    return find(id).orElseThrow();
  }

  public List<Community> visible(Actor actor, int page, int size) {
    return db.query(
        "SELECT * FROM communities c WHERE is_private=false OR owner_id=? OR EXISTS(SELECT 1 FROM"
            + " community_memberships m WHERE m.community_id=c.id AND m.account_id=?) ORDER BY id"
            + " DESC LIMIT ? OFFSET ?",
        MAPPER,
        actor.referenceId(),
        actor.accountId(),
        size,
        page * size);
  }

  public void join(long id, String account) {
    if (!member(id, account))
      db.update(
          "INSERT INTO community_memberships(community_id,account_id) VALUES(?,?)", id, account);
  }

  public void leave(long id, String account) {
    db.update(
        "DELETE FROM community_memberships WHERE community_id=? AND account_id=?", id, account);
  }

  public void delete(long id) {
    db.update("DELETE FROM communities WHERE id=?", id);
  }

  public String support(long id, String account, String description) {
    String key = UUID.randomUUID().toString();
    db.update(
        "INSERT INTO"
            + " community_support_requests(id,community_id,account_id,description,status,created_at)"
            + " VALUES(?,?,?,?,'ACTIVE',?)",
        key,
        id,
        account,
        description,
        java.sql.Timestamp.from(Instant.now()));
    return key;
  }

  public List<Map<String, Object>> supportRequests(long id, int page) {
    return db.queryForList(
        "SELECT * FROM community_support_requests WHERE community_id=? ORDER BY created_at DESC"
            + " LIMIT 50 OFFSET ?",
        id,
        page * 50);
  }

  public Optional<String> supportOwner(long id, String request) {
    return db
        .query(
            "SELECT account_id FROM community_support_requests WHERE id=? AND community_id=?",
            (r, n) -> r.getString(1),
            request,
            id)
        .stream()
        .findFirst();
  }

  public void resolve(long id, String request) {
    db.update(
        "UPDATE community_support_requests SET status='RESOLVED' WHERE id=? AND community_id=?",
        request,
        id);
  }
}
