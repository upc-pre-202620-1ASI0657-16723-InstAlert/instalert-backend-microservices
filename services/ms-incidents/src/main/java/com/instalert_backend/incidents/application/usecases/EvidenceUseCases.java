package com.instalert_backend.incidents.application.usecases;

import static com.instalert.chassis.ApplicationFailure.Kind.*;

import com.instalert.chassis.*;
import com.instalert_backend.incidents.application.ports.EvidenceStorage;
import com.instalert_backend.incidents.domain.model.valueobjects.EvidenceContent;
import com.instalert_backend.incidents.domain.repositories.EvidenceMetadata;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class EvidenceUseCases {
  public record Download(byte[] bytes, String type) {}

  private final IncidentQueries reports;
  private final EvidenceMetadata metadata;
  private final EvidenceStorage storage;

  public EvidenceUseCases(
      IncidentQueries reports, EvidenceMetadata metadata, EvidenceStorage storage) {
    this.reports = reports;
    this.metadata = metadata;
    this.storage = storage;
  }

  public void authorize(Actor actor, long incident) {
    reports.get(incident).authorizeMutation(actor);
  }

  public List<Map<String, Object>> list(Actor actor, long incident) {
    authorize(actor, incident);
    return metadata.list(incident);
  }

  public Map<String, Object> upload(
      Actor actor, long incident, String filename, String type, byte[] bytes) {
    authorize(actor, incident);
    var content = EvidenceContent.validate(filename, type, bytes);
    String id = UUID.randomUUID().toString();
    metadata.pending(id, incident, content.name(), content.type(), bytes.length, Instant.now());
    try {
      storage.write(id, content.bytes());
      metadata.state(id, "AVAILABLE");
    } catch (IOException failure) {
      metadata.state(id, "FAILED");
      try {
        storage.cleanup(id);
      } catch (IOException cleanup) {
        failure.addSuppressed(cleanup);
      }
      throw new ApplicationFailure(UNAVAILABLE, "Storage unavailable");
    }
    return metadata.find(incident, id).orElseThrow();
  }

  public Download download(Actor actor, long incident, String id) {
    authorize(actor, incident);
    var row =
        metadata
            .find(incident, id)
            .orElseThrow(() -> new ApplicationFailure(NOT_FOUND, "Evidence not found"));
    ApplicationFailure.require(
        "AVAILABLE".equals(row.get("state")), CONFLICT, "Evidence is not available");
    ApplicationFailure.require(storage.exists(id), UNAVAILABLE, "Evidence object missing");
    try {
      return new Download(storage.read(id), row.get("content_type").toString());
    } catch (IOException error) {
      throw new ApplicationFailure(UNAVAILABLE, "Storage unavailable");
    }
  }

  public void recover() {
    for (String id : metadata.pendingBefore(Instant.now().minusSeconds(120))) {
      metadata.state(id, storage.exists(id) ? "AVAILABLE" : "FAILED");
      try {
        storage.cleanupPart(id);
      } catch (IOException ignored) {
      }
    }
  }
}
