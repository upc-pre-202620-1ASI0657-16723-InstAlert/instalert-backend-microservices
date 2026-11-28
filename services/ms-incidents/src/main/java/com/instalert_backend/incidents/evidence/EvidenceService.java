package com.instalert_backend.incidents.evidence;

import com.instalert_backend.incidents.application.usecases.EvidenceUseCases;
import com.instalert_backend.transition.CurrentActor;
import java.io.IOException;
import java.util.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Compatibility facade for REST multipart and the scheduled recovery entry point. */
@Service
public class EvidenceService {
  private final EvidenceUseCases cases;
  private final CurrentActor actor;

  public EvidenceService(EvidenceUseCases cases, CurrentActor actor) {
    this.cases = cases;
    this.actor = actor;
  }

  public void authorize(long id) {
    cases.authorize(actor.get(), id);
  }

  public List<Map<String, Object>> list(long id) {
    return cases.list(actor.get(), id);
  }

  public Map<String, Object> upload(long id, MultipartFile file) throws IOException {
    com.instalert.chassis.ApplicationFailure.require(
        file.getSize() > 0 && file.getSize() <= 5 * 1024 * 1024,
        com.instalert.chassis.ApplicationFailure.Kind.INVALID,
        "File must be at most 5 MB");
    return cases.upload(
        actor.get(), id, file.getOriginalFilename(), file.getContentType(), file.getBytes());
  }

  public record Download(byte[] bytes, String type) {}

  public Download download(long incident, UUID id) {
    var result = cases.download(actor.get(), incident, id.toString());
    return new Download(result.bytes(), result.type());
  }

  @Scheduled(fixedDelay = 60000)
  public void recover() {
    cases.recover();
  }
}
