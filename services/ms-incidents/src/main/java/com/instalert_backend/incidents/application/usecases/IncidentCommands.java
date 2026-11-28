package com.instalert_backend.incidents.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.repositories.ReportStore;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IncidentCommands {
  public record Create(
      Long claimedOwner,
      String type,
      String severity,
      String address,
      String description,
      Double latitude,
      Double longitude,
      String timeReported) {}

  private final ReportStore store;
  private final IncidentQueries queries;

  public IncidentCommands(ReportStore store, IncidentQueries queries) {
    this.store = store;
    this.queries = queries;
  }

  @Transactional
  public Incident create(Actor actor, Create c) {
    ApplicationFailure.require(
        c.claimedOwner() == null || Policies.owner(c.claimedOwner()).isSatisfiedBy(actor),
        FORBIDDEN,
        "Invalid report owner");
    try {
      if (Instant.parse(c.timeReported()).isAfter(Instant.now().plusSeconds(60)))
        throw new IllegalArgumentException();
    } catch (Exception e) {
      throw new ApplicationFailure(INVALID, "Invalid report date");
    }
    ApplicationFailure.require(
        c.latitude() != null
            && c.longitude() != null
            && Double.isFinite(c.latitude())
            && Double.isFinite(c.longitude())
            && Math.abs(c.latitude()) <= 90
            && Math.abs(c.longitude()) <= 180,
        INVALID,
        "Invalid coordinates");
    ApplicationFailure.require(
        c.type() != null
            && !c.type().isBlank()
            && c.address() != null
            && !c.address().isBlank()
            && c.description() != null
            && !c.description().isBlank(),
        INVALID,
        "Missing report fields");
    ApplicationFailure.require(
        c.severity() == null
            || java.util.Set.of("HIGH", "MEDIUM", "LOW", "CRITICAL").contains(c.severity()),
        INVALID,
        "Invalid severity");
    return store.insert(
        new Incident(
            actor.referenceId(),
            c.type(),
            c.severity() == null ? "MEDIUM" : c.severity(),
            c.address(),
            c.description(),
            "ACTIVE",
            c.latitude(),
            c.longitude(),
            c.timeReported()));
  }

  @Transactional
  public Incident update(Actor actor, long id, String status) {
    var report = queries.get(id);
    report.authorizeMutation(actor);
    report.transitionTo(status);
    store.update(report);
    return report;
  }

  @Transactional
  public void delete(Actor actor, long id) {
    var report = queries.get(id);
    report.authorizeMutation(actor);
    report.markDeleted();
    store.update(report);
  }
}
