package com.instalert_backend.incidents.infrastructure.persistence.jdbc;

import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.model.queries.ReportSearch;
import com.instalert_backend.incidents.domain.repositories.ReportStore;
import java.util.*;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcReportStore implements ReportStore {
  private final JdbcTemplate db;

  public JdbcReportStore(JdbcTemplate db) {
    this.db = db;
  }

  private static final RowMapper<Incident> MAPPER =
      (r, n) ->
          new Incident(
              r.getLong("id"),
              r.getLong("user_id"),
              r.getString("type"),
              r.getString("severity"),
              r.getString("address"),
              r.getString("description"),
              r.getString("status"),
              r.getDouble("latitude"),
              r.getDouble("longitude"),
              r.getString("time_reported"));

  public Optional<Incident> find(long id) {
    return db.query("SELECT * FROM incidents WHERE id=? AND status<>'DELETED'", MAPPER, id).stream()
        .findFirst();
  }

  public Incident insert(Incident r) {
    var keys = new org.springframework.jdbc.support.GeneratedKeyHolder();
    Object[] values = {
      r.getUserId(),
      r.getType(),
      r.getSeverity(),
      r.getAddress(),
      r.getDescription(),
      r.getLatitude(),
      r.getLongitude(),
      r.getTimeReported()
    };
    db.update(
        c -> {
          var s =
              c.prepareStatement(
                  "INSERT INTO"
                      + " incidents(created_at,updated_at,user_id,type,severity,address,description,status,latitude,longitude,time_reported)"
                      + " VALUES(CURRENT_TIMESTAMP,CURRENT_TIMESTAMP,?,?,?,?,?,'ACTIVE',?,?,?)",
                  new String[] {"id"});
          for (int i = 0; i < values.length; i++) s.setObject(i + 1, values[i]);
          return s;
        },
        keys);
    return find(keys.getKey().longValue()).orElseThrow();
  }

  public void update(Incident r) {
    db.update(
        "UPDATE incidents SET status=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
        r.getStatus(),
        r.getId());
  }

  public Page search(ReportSearch s) {
    var sql = new StringBuilder(" FROM incidents WHERE status<>'DELETED'");
    var args = new ArrayList<Object>();
    for (var pair :
        new String[][] {{"type", s.type()}, {"severity", s.severity()}, {"status", s.status()}})
      if (pair[1] != null) {
        sql.append(" AND ").append(pair[0]).append("=?");
        args.add(pair[1]);
      }
    if (s.from() != null) {
      sql.append(" AND time_reported>=?");
      args.add(s.from().toString());
    }
    if (s.to() != null) {
      sql.append(" AND time_reported<=?");
      args.add(s.to().toString());
    }
    if (s.minLat() != null) {
      sql.append(" AND latitude BETWEEN ? AND ? AND longitude BETWEEN ? AND ?");
      args.addAll(List.of(s.minLat(), s.maxLat(), s.minLng(), s.maxLng()));
    }
    long total = db.queryForObject("SELECT COUNT(*)" + sql, Long.class, args.toArray());
    args.add(s.size());
    args.add(s.page() * s.size());
    return new Page(
        db.query("SELECT *" + sql + " ORDER BY id DESC LIMIT ? OFFSET ?", MAPPER, args.toArray()),
        s.page(),
        s.size(),
        total,
        (total + s.size() - 1) / s.size());
  }
}
