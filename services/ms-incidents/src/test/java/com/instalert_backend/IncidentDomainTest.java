package com.instalert_backend;

import static org.junit.jupiter.api.Assertions.*;

import com.instalert.chassis.*;
import com.instalert_backend.incidents.domain.model.aggregates.Incident;
import com.instalert_backend.incidents.domain.model.queries.ReportSearch;
import com.instalert_backend.incidents.domain.model.valueobjects.EvidenceContent;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.Test;

class IncidentDomainTest {
  Incident report() {
    return new Incident(
        1L,
        7L,
        "TEST",
        "HIGH",
        "Address",
        "Description",
        "ACTIVE",
        -12d,
        -77d,
        Instant.now().toString());
  }

  @Test
  void strangerCannotMutateReport() {
    var r = report();
    assertThrows(
        ApplicationFailure.class,
        () -> r.authorizeMutation(new Actor("other", 8, Set.of("ROLE_USER"))));
    assertEquals("ACTIVE", r.getStatus());
  }

  @Test
  void ownerAndAdministratorCanMutate() {
    var r = report();
    r.authorizeMutation(new Actor("owner", 7, Set.of("ROLE_USER")));
    r.authorizeMutation(new Actor("admin", 8, Set.of("ROLE_ADMIN")));
    r.transitionTo("RESOLVED");
    assertEquals("RESOLVED", r.getStatus());
  }

  @Test
  void invalidTransitionIsRejectedWithoutMutation() {
    var r = report();
    assertThrows(ApplicationFailure.class, () -> r.transitionTo("INVENTED"));
    assertEquals("ACTIVE", r.getStatus());
  }

  @Test
  void softDeletionRetainsTheIdentity() {
    var r = report();
    r.markDeleted();
    assertEquals(1L, r.getId());
    assertEquals("DELETED", r.getStatus());
  }

  @Test
  void queryRejectsIncompleteGeographicBox() {
    assertThrows(
        ApplicationFailure.class,
        () -> new ReportSearch(null, null, null, null, null, -12d, null, null, null, 0, 10));
  }

  @Test
  void queryRejectsUnboundedPagination() {
    assertThrows(
        ApplicationFailure.class,
        () -> new ReportSearch(null, null, null, null, null, null, null, null, null, 0, 101));
  }

  @Test
  void queryRejectsReversedDates() {
    assertThrows(
        ApplicationFailure.class,
        () ->
            new ReportSearch(
                null,
                null,
                null,
                Instant.now().plusSeconds(10),
                Instant.now(),
                null,
                null,
                null,
                null,
                0,
                10));
  }

  @Test
  void evidenceRequiresMatchingContentAndCopiesBytes() {
    byte[] bytes = "%PDF-test".getBytes();
    var content = EvidenceContent.validate("../proof.pdf", "application/pdf", bytes);
    bytes[0] = 0;
    assertEquals('%', content.bytes()[0]);
    assertFalse(content.name().contains("/"));
    assertThrows(
        ApplicationFailure.class,
        () -> EvidenceContent.validate("proof.png", "image/png", "%PDF-test".getBytes()));
  }

  @Test
  void emptyAndOversizedEvidenceAreRejected() {
    assertThrows(
        ApplicationFailure.class,
        () -> EvidenceContent.validate("x", "application/pdf", new byte[0]));
    assertThrows(
        ApplicationFailure.class,
        () -> EvidenceContent.validate("x", "application/pdf", new byte[5 * 1024 * 1024 + 1]));
  }
}
