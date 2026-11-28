package com.instalert_backend.communities.interfaces.rest;

import com.instalert_backend.communities.application.usecases.*;
import com.instalert_backend.transition.CurrentActor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/communities")
@io.swagger.v3.oas.annotations.tags.Tag(name = "Communities")
public class CommunitiesController {
  private final CommunityCommands commands;
  private final CommunityQueries queries;
  private final CurrentActor actor;

  public CommunitiesController(
      CommunityCommands commands, CommunityQueries queries, CurrentActor actor) {
    this.commands = commands;
    this.queries = queries;
    this.actor = actor;
  }

  public record Create(
      @NotBlank @Size(max = 100) String name,
      @Size(max = 255) String description,
      boolean isPrivate,
      Long ownerId) {}

  public record Support(@NotBlank @Size(max = 1000) String description) {}

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Object create(@Valid @RequestBody Create c) {
    return commands.create(actor.get(), c.name(), c.description(), c.isPrivate(), c.ownerId());
  }

  @GetMapping
  public Object list(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
    return queries.list(actor.get(), page, size);
  }

  @GetMapping("/{id}")
  public Object get(@PathVariable long id) {
    return queries.get(actor.get(), id);
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void delete(@PathVariable long id) {
    commands.delete(actor.get(), id);
  }

  @PostMapping("/{id}/members/me")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void join(@PathVariable long id) {
    commands.join(actor.get(), id);
  }

  @DeleteMapping("/{id}/members/me")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void leave(@PathVariable long id) {
    commands.leave(actor.get(), id);
  }

  @PostMapping("/{id}/support-requests")
  @ResponseStatus(HttpStatus.CREATED)
  public Object support(@PathVariable long id, @Valid @RequestBody Support body) {
    return commands.support(actor.get(), id, body.description());
  }

  @GetMapping("/{id}/support-requests")
  public Object support(@PathVariable long id, @RequestParam(defaultValue = "0") int page) {
    return queries.support(actor.get(), id, page);
  }

  @PutMapping("/{id}/support-requests/{requestId}/resolve")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void resolve(@PathVariable long id, @PathVariable UUID requestId) {
    commands.resolve(actor.get(), id, requestId.toString());
  }
}
