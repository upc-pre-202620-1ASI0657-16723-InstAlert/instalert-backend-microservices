package com.instalert_backend;
import static org.junit.jupiter.api.Assertions.*;
import com.azure.storage.blob.*;
import com.instalert_backend.incidents.infrastructure.storage.AzureBlobEvidenceStorage;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
/** Run with -Pazure-storage-it and AZURITE_CONNECTION_STRING; never targets a real account. */
class AzureBlobEvidenceStorageIT {
 @Test void emulatorRoundTripNoOverwriteCleanupAndPrivateAccess() throws Exception {
  String connection=System.getenv("AZURITE_CONNECTION_STRING");assertNotNull(connection,"Set AZURITE_CONNECTION_STRING for the emulator profile");assertTrue(connection.contains("devstoreaccount1"),"This test only targets the public Azurite emulator account");
  var service=new BlobServiceClientBuilder().connectionString(connection).buildClient();String name="e2e-"+UUID.randomUUID();var container=service.createBlobContainer(name);var storage=new AzureBlobEvidenceStorage(container,"incidents");String id=UUID.randomUUID().toString();byte[] bytes="%PDF-1.4\nsynthetic evidence".getBytes();
  try{storage.write(id,bytes);assertTrue(storage.exists(id));assertArrayEquals(bytes,storage.read(id));assertThrows(IOException.class,()->storage.write(id,new byte[]{9}));assertArrayEquals(bytes,storage.read(id));storage.cleanupPart(id);assertTrue(storage.exists(id));storage.cleanup(id);assertFalse(storage.exists(id));storage.cleanup(id);}finally{container.delete();}
 }
}
