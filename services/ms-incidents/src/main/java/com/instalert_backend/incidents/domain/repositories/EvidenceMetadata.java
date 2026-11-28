package com.instalert_backend.incidents.domain.repositories;

import java.time.Instant;
import java.util.*;

public interface EvidenceMetadata {
  List<Map<String, Object>> list(long incident);

  void pending(String id, long incident, String name, String type, int size, Instant now);

  void state(String id, String state);

  Optional<Map<String, Object>> find(long incident, String id);

  List<String> pendingBefore(Instant time);
}
