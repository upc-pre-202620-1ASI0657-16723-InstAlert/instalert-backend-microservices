package com.instalert_backend.incidents.interfaces.rest;

import com.instalert_backend.incidents.application.usecases.*;
import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.model.queries.ReportSearch;
import com.instalert_backend.incidents.interfaces.rest.resources.IncidentResource;
import com.instalert_backend.transition.CurrentActor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/incidents")
@io.swagger.v3.oas.annotations.tags.Tag(
    name = "Incidents",
    description = "Authenticated report map and owner-managed reports")
public class IncidentsController {
  private final IncidentCommands commands;
  private final IncidentQueries queries;
  private final CurrentActor actor;

  public IncidentsController(
      IncidentCommands commands, IncidentQueries queries, CurrentActor actor) {
    this.commands = commands;
    this.queries = queries;
    this.actor = actor;
  }

  public record Create(
      Long userId,
      @NotBlank @Size(max = 100) String type,
      @Pattern(regexp = "HIGH|MEDIUM|LOW|CRITICAL") String severity,
      @NotBlank @Size(max = 255) String address,
      @NotBlank @Size(max = 255) String description,
      @Pattern(regexp = "ACTIVE") String status,
      @NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
      @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude,
      @NotBlank String timeReported) {}

  public record State(@NotNull @Pattern(regexp = "ACTIVE|RESOLVED|CLOSED") String status) {}

  private static IncidentResource dto(Incident r) {
    return new IncidentResource(
        r.getId(),
        r.getUserId(),
        r.getType(),
        r.getSeverity(),
        r.getAddress(),
        r.getDescription(),
        r.getStatus(),
        r.getLatitude(),
        r.getLongitude(),
        r.getTimeReported());
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public IncidentResource create(@Valid @RequestBody Create c) {
    return dto(
        commands.create(
            actor.get(),
            new IncidentCommands.Create(
                c.userId(),
                c.type(),
                c.severity(),
                c.address(),
                c.description(),
                c.latitude(),
                c.longitude(),
                c.timeReported())));
  }

  @GetMapping("/{id}")
  public IncidentResource get(@PathVariable long id) {
    return dto(queries.get(id));
  }

  @GetMapping
  public Object query(
      @RequestParam(required = false) String type,
      @RequestParam(required = false) String severity,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) Instant from,
      @RequestParam(required = false) Instant to,
      @RequestParam(required = false) Double minLat,
      @RequestParam(required = false) Double maxLat,
      @RequestParam(required = false) Double minLng,
      @RequestParam(required = false) Double maxLng,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "50") int size,
      @RequestParam(defaultValue = "false") boolean paged) {
    var result =
        queries.search(
            new ReportSearch(
                type, severity, status, from, to, minLat, maxLat, minLng, maxLng, page, size));
    var rows = result.content().stream().map(IncidentsController::dto).toList();
    return paged
        ? Map.of(
            "content",
            rows,
            "page",
            result.page(),
            "size",
            result.size(),
            "totalElements",
            result.totalElements(),
            "totalPages",
            result.totalPages())
        : rows;
  }

  @PutMapping("/{id}/status")
  public IncidentResource update(@PathVariable long id, @Valid @RequestBody State s) {
    return dto(commands.update(actor.get(), id, s.status()));
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    commands.delete(actor.get(), id);
  }
}
