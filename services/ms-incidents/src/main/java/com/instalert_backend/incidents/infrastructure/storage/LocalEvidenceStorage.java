package com.instalert_backend.incidents.infrastructure.storage;

import com.instalert_backend.incidents.application.ports.EvidenceStorage;
import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name="evidence.storage.provider", havingValue="local", matchIfMissing=true)
public class LocalEvidenceStorage implements EvidenceStorage {
  private final Path root;

  public LocalEvidenceStorage(@Value("${evidence.storage.path}") String root) throws IOException {
    this.root = Path.of(root).toAbsolutePath().normalize();
    Files.createDirectories(this.root);
  }

  private Path path(String id, String suffix) {
    return root.resolve(UUID.fromString(id) + suffix);
  }

  public void write(String id, byte[] bytes) throws IOException {
    Files.write(path(id, ".part"), bytes, StandardOpenOption.CREATE_NEW);
    Files.move(path(id, ".part"), path(id, ""), StandardCopyOption.ATOMIC_MOVE);
  }

  public void cleanupPart(String id) throws IOException {
    Files.deleteIfExists(path(id, ".part"));
  }

  public void cleanup(String id) throws IOException {
    cleanupPart(id);
    Files.deleteIfExists(path(id, ""));
  }

  public boolean exists(String id) {
    return Files.isRegularFile(path(id, ""));
  }

  public byte[] read(String id) throws IOException {
    return Files.readAllBytes(path(id, ""));
  }
}
