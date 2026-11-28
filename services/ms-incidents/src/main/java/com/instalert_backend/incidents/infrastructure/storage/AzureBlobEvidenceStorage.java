package com.instalert_backend.incidents.infrastructure.storage;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobContainerClient;

import com.instalert.chassis.ApplicationFailure;
import com.instalert_backend.incidents.application.ports.EvidenceStorage;
import java.io.IOException;
import java.util.UUID;

/** Private objects; authorization remains in EvidenceUseCases. Never returns public URLs/SAS. */
public final class AzureBlobEvidenceStorage implements EvidenceStorage {
  private final BlobContainerClient container;
  private final String prefix;
  public AzureBlobEvidenceStorage(BlobContainerClient container, String prefix) {
    if (!prefix.matches("[a-zA-Z0-9/_-]+")) throw new IllegalArgumentException("Invalid blob prefix");
    this.container=container; this.prefix=prefix.replaceAll("/+$", "")+"/";
  }
  private String key(String id) { return prefix+UUID.fromString(id); }
  public void write(String id, byte[] bytes) throws IOException {
    String objectKey=key(id);
    try { container.getBlobClient(objectKey).upload(BinaryData.fromBytes(bytes), false); }
    catch (RuntimeException failure) { throw new IOException("Blob upload unavailable",failure); }
  }
  public void checkConnection() { container.getProperties(); }
  public boolean exists(String id) {
    String objectKey=key(id);
    try { return container.getBlobClient(objectKey).exists(); }
    catch (RuntimeException failure) { throw new ApplicationFailure(ApplicationFailure.Kind.UNAVAILABLE,"Blob storage unavailable"); }
  }
  public byte[] read(String id) throws IOException {
    String objectKey=key(id);
    try { return container.getBlobClient(objectKey).downloadContent().toBytes(); }
    catch (RuntimeException failure) { throw new IOException("Blob download unavailable",failure); }
  }
  public void cleanup(String id) throws IOException {
    String objectKey=key(id);
    try { container.getBlobClient(objectKey).deleteIfExists(); }
    catch (RuntimeException failure) { throw new IOException("Blob cleanup unavailable",failure); }
  }
  // Put Blob/committed block lists are atomic; no visible partial object is created.
  public void cleanupPart(String id) { UUID.fromString(id); }
}
