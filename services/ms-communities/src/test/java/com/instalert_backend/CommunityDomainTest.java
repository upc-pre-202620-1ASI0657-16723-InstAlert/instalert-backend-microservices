package com.instalert_backend;

import static org.junit.jupiter.api.Assertions.*;

import com.instalert.chassis.*;
import com.instalert_backend.communities.domain.model.aggregates.*;
import com.instalert_backend.communities.domain.model.valueobjects.MonitoringPermission;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CommunityDomainTest {
  final Actor owner = new Actor("owner", 1, Set.of("ROLE_USER")),
      other = new Actor("other", 2, Set.of("ROLE_USER"));

  Community privateGroup() {
    return new Community(1L, "Private", "Description", true, 1L);
  }

  @Test
  void privateVisibilityRequiresOwnerOrMembership() {
    assertThrows(ApplicationFailure.class, () -> privateGroup().requireReadable(other, false));
    privateGroup().requireReadable(other, true);
    privateGroup().requireReadable(owner, false);
  }

  @Test
  void membershipIsRequiredForSupportEvenInPublicCommunities() {
    var c = new Community(1L, "Public", "", false, 1L);
    assertThrows(ApplicationFailure.class, () -> c.requireMembership(other, false));
    c.requireMembership(other, true);
  }

  @Test
  void privateJoinCannotBeForged() {
    assertThrows(ApplicationFailure.class, () -> privateGroup().requireJoin(other));
  }

  @Test
  void ownerCannotAbandonTheCommunity() {
    assertThrows(ApplicationFailure.class, () -> privateGroup().requireLeave(owner));
  }

  @Test
  void invitationCanOnlyBeAcceptedByItsRecipient() {
    var link = new TrustLink("x", "owner", "other", "PENDING");
    assertThrows(ApplicationFailure.class, () -> link.requireAccept("owner"));
    link.requireAccept("other");
  }

  @Test
  void revokedInvitationCannotBeAcceptedAgain() {
    assertThrows(
        ApplicationFailure.class,
        () -> new TrustLink("x", "owner", "other", "REVOKED").requireAccept("other"));
  }

  @Test
  void eitherParticipantCanRevokeButStrangerCannot() {
    var link = new TrustLink("x", "owner", "other", "ACCEPTED");
    link.requireRevoke("owner");
    link.requireRevoke("other");
    assertThrows(ApplicationFailure.class, () -> link.requireRevoke("stranger"));
  }

  @Test
  void monitoringScopeAndLifetimeAreBounded() {
    var now = Instant.now();
    new MonitoringPermission("a", "b", "EMERGENCY_STATUS", now.plusSeconds(60)).validateAt(now);
    assertThrows(
        ApplicationFailure.class,
        () ->
            new MonitoringPermission("a", "b", "GPS_TRACKING", now.plusSeconds(60))
                .validateAt(now));
    assertThrows(
        ApplicationFailure.class,
        () ->
            new MonitoringPermission("a", "b", "EMERGENCY_STATUS", now.plusSeconds(86401))
                .validateAt(now));
  }

  @Test
  void expiredMonitoringPermissionIsInvalid() {
    var now = Instant.now();
    assertThrows(
        ApplicationFailure.class,
        () -> new MonitoringPermission("a", "b", "EMERGENCY_STATUS", now).validateAt(now));
  }
}
