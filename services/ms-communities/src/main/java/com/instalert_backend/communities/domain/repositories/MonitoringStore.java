package com.instalert_backend.communities.domain.repositories;

import com.instalert_backend.communities.domain.model.valueobjects.MonitoringPermission;
import java.time.Instant;
import java.util.*;

public interface MonitoringStore {
  boolean accepted(String owner, String recipient);

  List<Map<String, Object>> grants(String account);

  String grant(MonitoringPermission permission);

  boolean revoke(String owner, String id);

  boolean permitted(String owner, String recipient, Instant at);
}
