package com.instalert_backend.communities.notifications;

import com.instalert_backend.communities.application.usecases.MonitoringUseCases;
import com.instalert_backend.transition.CurrentActor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/communities")
public class MonitoringController {
  private final MonitoringUseCases cases;
  private final CurrentActor actor;

  public MonitoringController(MonitoringUseCases cases, CurrentActor actor) {
    this.cases = cases;
    this.actor = actor;
  }

  public record Grant(
      @NotNull UUID accountId,
      @NotNull Instant expiresAt,
      @NotNull @Pattern(regexp = "EMERGENCY_STATUS") String scope) {}

  @GetMapping("/monitoring-grants")
  public Object grants() {
    return cases.grants(actor.get());
  }

  @PostMapping("/monitoring-grants")
  @ResponseStatus(HttpStatus.CREATED)
  public Object grant(@Valid @RequestBody Grant g) {
    return cases.grant(actor.get(), g.accountId().toString(), g.scope(), g.expiresAt());
  }

  @DeleteMapping("/monitoring-grants/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revoke(@PathVariable UUID id) {
    cases.revoke(actor.get(), id.toString());
  }

  @GetMapping("/monitoring/{accountId}")
  public Object monitor(@PathVariable UUID accountId) {
    return cases.monitor(actor.get(), accountId.toString());
  }
}
