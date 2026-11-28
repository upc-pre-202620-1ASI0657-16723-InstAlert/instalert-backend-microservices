package com.instalert_backend.incidents.application.ports;

import java.io.IOException;

public interface EvidenceStorage {
  void write(String id, byte[] bytes) throws IOException;

  void cleanup(String id) throws IOException;

  void cleanupPart(String id) throws IOException;

  boolean exists(String id);

  byte[] read(String id) throws IOException;
}
