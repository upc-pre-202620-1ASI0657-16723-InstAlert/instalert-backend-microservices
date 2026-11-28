package com.instalert_backend.communities.infrastructure.persistence.jdbc;

import com.instalert_backend.communities.domain.model.aggregates.TrustLink;
import com.instalert_backend.communities.domain.model.valueobjects.EmergencyNotice;
import com.instalert_backend.communities.domain.repositories.NotificationStore;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcNotificationStore implements NotificationStore {
  private final JdbcTemplate db;

  public JdbcNotificationStore(JdbcTemplate db) {
    this.db = db;
  }

  public List<Map<String, Object>> contacts(String me) {
    return db.queryForList(
        "SELECT id, requester, recipient, status FROM notification_contacts WHERE requester=? OR"
            + " recipient=?",
        me,
        me);
  }

  public Optional<Map<String, Object>> pair(String key) {
    return db
        .queryForList("SELECT id,status FROM notification_contacts WHERE pair_key=?", key)
        .stream()
        .findFirst();
  }

  public Optional<TrustLink> link(String id) {
    return db
        .query(
            "SELECT id,requester,recipient,status FROM notification_contacts WHERE id=? FOR UPDATE",
            (r, n) -> new TrustLink(r.getString(1), r.getString(2), r.getString(3), r.getString(4)),
            id)
        .stream()
        .findFirst();
  }

  public void invite(String id, String pair, String requester, String recipient) {
    db.update(
        "INSERT INTO notification_contacts(id,pair_key,requester,recipient,status)"
            + " VALUES(?,?,?,?,'PENDING')",
        id,
        pair,
        requester,
        recipient);
  }

  public void status(String id, String status) {
    if ("ACCEPTED".equals(status))
      db.update(
          "UPDATE notification_contacts SET"
              + " status=?,accepted_at=COALESCE(accepted_at,CURRENT_TIMESTAMP(6)) WHERE id=?",
          status,
          id);
    else db.update("UPDATE notification_contacts SET status=? WHERE id=?", status, id);
  }

  public List<Map<String, Object>> inbox(String me, int page) {
    return db.queryForList(
        "SELECT id,event_id,alert_id,event_type,payload,received_at,read_at FROM"
            + " community_alert_inbox WHERE recipient=? ORDER BY received_at DESC,id LIMIT 50"
            + " OFFSET ?",
        me,
        page * 50);
  }

  public boolean read(String me, String id) {
    return db.update(
            "UPDATE community_alert_inbox SET read_at=COALESCE(read_at,CURRENT_TIMESTAMP(6)) WHERE"
                + " id=? AND recipient=?",
            id,
            me)
        > 0;
  }

  public boolean enabled(String me) {
    var rows =
        db.queryForList(
            "SELECT enabled FROM community_notification_preferences WHERE account_id=?", me);
    return rows.isEmpty() || ((Number) rows.getFirst().get("enabled")).intValue() == 1;
  }

  public void preference(String me, boolean enabled) {
    db.update("DELETE FROM community_notification_preferences WHERE account_id=?", me);
    db.update(
        "INSERT INTO community_notification_preferences(account_id,enabled) VALUES(?,?)",
        me,
        enabled ? 1 : 0);
  }

  public boolean processed(String event) {
    return !db.queryForList(
            "SELECT event_id FROM community_processed_alert_events WHERE event_id=?", event)
        .isEmpty();
  }

  public void processed(EmergencyNotice n) {
    db.update(
        "INSERT INTO community_processed_alert_events(event_id,alert_id) VALUES(?,?)",
        n.eventId(),
        n.alertId());
  }

  public List<String> acceptedBefore(String owner, Instant at) {
    return db.query(
        "SELECT CASE WHEN requester=? THEN recipient ELSE requester END AS target FROM"
            + " notification_contacts WHERE status='ACCEPTED' AND accepted_at<=? AND (requester=?"
            + " OR recipient=?)",
        (r, n) -> r.getString("target"),
        owner,
        java.sql.Timestamp.from(at),
        owner,
        owner);
  }

  public void recipient(String alert, String recipient) {
    db.update(
        "INSERT INTO community_alert_recipients(alert_id,recipient) VALUES(?,?)", alert, recipient);
  }

  public List<String> recipients(String alert) {
    return db.query(
        "SELECT recipient FROM community_alert_recipients WHERE alert_id=?",
        (r, n) -> r.getString(1),
        alert);
  }

  public void deliver(EmergencyNotice n, String recipient) {
    db.update(
        "INSERT INTO community_alert_inbox(id,event_id,alert_id,recipient,event_type,payload)"
            + " VALUES(?,?,?,?,?,?)",
        UUID.randomUUID().toString(),
        n.eventId(),
        n.alertId(),
        recipient,
        n.type(),
        n.payload());
  }
}
