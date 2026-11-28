package com.instalert_backend.communities.domain.model.aggregates;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.communities.domain.model.commands.CreateCommunityCommand;
import com.instalert_backend.communities.domain.model.events.CommunityCreatedEvent;
import lombok.Getter;

public class Community {
  @Getter private Long id;

  @Getter private String name;

  @Getter private String description;

  @Getter private boolean isPrivate;

  @Getter private Long ownerId;

  public Community() {}

  public Community(CreateCommunityCommand command) {
    this.name = command.name();
    this.description = command.description();
    this.isPrivate = command.isPrivate();
    this.ownerId = command.ownerId();
  }

  public Community(Long id, String name, String description, boolean isPrivate, Long ownerId) {
    this.id = id;
    this.name = name;
    this.description = description;
    this.isPrivate = isPrivate;
    this.ownerId = ownerId;
  }

  private final java.util.List<CommunityCreatedEvent> events = new java.util.ArrayList<>();

  public java.util.List<CommunityCreatedEvent> domainEvents() {
    return java.util.List.copyOf(events);
  }

  public void clearDomainEvents() {
    events.clear();
  }

  public boolean ownedBy(Actor actor) {
    return Policies.ownerOrAdmin(ownerId).isSatisfiedBy(actor);
  }

  public void requireReadable(Actor actor, boolean member) {
    ApplicationFailure.require(
        !isPrivate || ownedBy(actor) || member, FORBIDDEN, "Private community");
  }

  public void requireMembership(Actor actor, boolean member) {
    ApplicationFailure.require(
        ownedBy(actor) || member, FORBIDDEN, "Community membership required");
  }

  public void requireJoin(Actor actor) {
    ApplicationFailure.require(!isPrivate || ownedBy(actor), FORBIDDEN, "Private community");
  }

  public void requireLeave(Actor actor) {
    ApplicationFailure.require(!ownedBy(actor), CONFLICT, "Owner cannot leave community");
  }

  public void onCreated() {
    events.add(new CommunityCreatedEvent(this.id, this.name, this.isPrivate));
  }
}
