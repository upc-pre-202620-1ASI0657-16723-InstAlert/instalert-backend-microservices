package com.instalert_backend.communities.infrastructure.persistence.jdbc;

import com.instalert_backend.communities.domain.model.valueobjects.MonitoringPermission;
import com.instalert_backend.communities.domain.repositories.MonitoringStore;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcMonitoringStore implements MonitoringStore {
  private final JdbcTemplate db;

  public JdbcMonitoringStore(JdbcTemplate db) {
    this.db = db;
  }

  public boolean accepted(String owner, String recipient) {
    return db.queryForObject(
            "SELECT COUNT(*) FROM notification_contacts WHERE status='ACCEPTED' AND ((requester=?"
                + " AND recipient=?) OR (requester=? AND recipient=?))",
            Integer.class,
            owner,
            recipient,
            recipient,
            owner)
        > 0;
  }

  public List<Map<String, Object>> grants(String me) {
    return db.queryForList(
        "SELECT * FROM monitoring_grants WHERE owner_account_id=? OR recipient_account_id=?",
        me,
        me);
  }

  public String grant(MonitoringPermission p) {
    String id = UUID.randomUUID().toString();
    db.update(
        "INSERT INTO monitoring_grants(id,owner_account_id,recipient_account_id,scope,expires_at)"
            + " VALUES(?,?,?,?,?)",
        id,
        p.owner(),
        p.recipient(),
        p.scope(),
        java.sql.Timestamp.from(p.expiresAt()));
    return id;
  }

  public boolean revoke(String owner, String id) {
    return db.update(
            "UPDATE monitoring_grants SET revoked=1 WHERE id=? AND owner_account_id=?", id, owner)
        > 0;
  }

  public boolean permitted(String owner, String recipient, Instant at) {
    return db.queryForObject(
            "SELECT COUNT(*) FROM monitoring_grants WHERE owner_account_id=? AND"
                + " recipient_account_id=? AND revoked=0 AND scope='EMERGENCY_STATUS' AND"
                + " expires_at>?",
            Integer.class,
            owner,
            recipient,
            java.sql.Timestamp.from(at))
        > 0;
  }
}
