package com.instalert_backend.incidents.domain.repositories;

import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.model.queries.ReportSearch;
import java.util.*;

public interface ReportStore {
  record Page(List<Incident> content, int page, int size, long totalElements, long totalPages) {}

  Optional<Incident> find(long id);

  Incident insert(Incident report);

  void update(Incident report);

  Page search(ReportSearch search);
}
