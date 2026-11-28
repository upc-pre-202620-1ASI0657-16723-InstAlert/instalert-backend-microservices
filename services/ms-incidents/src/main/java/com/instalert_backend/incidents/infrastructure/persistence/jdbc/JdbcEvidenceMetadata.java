package com.instalert_backend.incidents.infrastructure.persistence.jdbc;

import com.instalert_backend.incidents.domain.repositories.EvidenceMetadata;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcEvidenceMetadata implements EvidenceMetadata {
  private final JdbcTemplate db;

  public JdbcEvidenceMetadata(JdbcTemplate db) {
    this.db = db;
  }

  public List<Map<String, Object>> list(long incident) {
    return db.queryForList(
        "SELECT id,original_name,content_type,byte_size,state FROM incident_evidences WHERE"
            + " incident_id=? ORDER BY created_at",
        incident);
  }

  public void pending(String id, long incident, String name, String type, int size, Instant now) {
    db.update(
        "INSERT INTO"
            + " incident_evidences(id,incident_id,original_name,content_type,byte_size,state,created_at)"
            + " VALUES(?,?,?,?,?,'PENDING',?)",
        id,
        incident,
        name,
        type,
        size,
        java.sql.Timestamp.from(now));
  }

  public void state(String id, String state) {
    db.update("UPDATE incident_evidences SET state=? WHERE id=?", state, id);
  }

  public Optional<Map<String, Object>> find(long incident, String id) {
    return db
        .queryForList(
            "SELECT id,original_name,content_type,byte_size,state FROM incident_evidences WHERE"
                + " id=? AND incident_id=?",
            id,
            incident)
        .stream()
        .findFirst();
  }

  public List<String> pendingBefore(Instant time) {
    return db.query(
        "SELECT id FROM incident_evidences WHERE state='PENDING' AND created_at<?",
        (r, n) -> r.getString(1),
        java.sql.Timestamp.from(time));
  }
}
