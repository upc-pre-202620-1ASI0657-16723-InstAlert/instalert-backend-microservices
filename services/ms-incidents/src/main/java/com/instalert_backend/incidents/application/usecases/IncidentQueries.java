package com.instalert_backend.incidents.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.NOT_FOUND;

import com.instalert.chassis.ApplicationFailure;
import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.model.queries.ReportSearch;
import com.instalert_backend.incidents.domain.repositories.ReportStore;
import org.springframework.stereotype.Service;

@Service
public class IncidentQueries {
  private final ReportStore store;

  public IncidentQueries(ReportStore store) {
    this.store = store;
  }

  public Incident get(long id) {
    return store.find(id).orElseThrow(() -> new ApplicationFailure(NOT_FOUND, "Report not found"));
  }

  public ReportStore.Page search(ReportSearch search) {
    return store.search(search);
  }
}
