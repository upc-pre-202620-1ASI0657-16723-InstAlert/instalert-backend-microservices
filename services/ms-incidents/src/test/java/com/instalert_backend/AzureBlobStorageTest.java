package com.instalert_backend;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.azure.core.util.BinaryData;
import com.azure.storage.blob.*;
import com.instalert_backend.incidents.infrastructure.storage.*;
import com.instalert.chassis.ApplicationFailure;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
class AzureBlobStorageTest {
 private final BlobContainerClient container=mock(BlobContainerClient.class);
 private final BlobClient blob=mock(BlobClient.class);
 private final String id=UUID.randomUUID().toString();
 private AzureBlobEvidenceStorage storage(){when(container.getBlobClient("incidents/"+id)).thenReturn(blob);return new AzureBlobEvidenceStorage(container,"incidents");}
 @Test void roundTripPreservesBytesWithoutPublicUrls(){var s=storage();byte[] bytes={1,2,3};when(blob.downloadContent()).thenReturn(BinaryData.fromBytes(bytes));assertDoesNotThrow(()->s.write(id,bytes));assertArrayEquals(bytes,assertDoesNotThrow(()->s.read(id)));verify(blob).upload(any(BinaryData.class),eq(false));}
 @Test void outagesDoNotBecomeMissingObjects(){var s=storage();when(blob.exists()).thenThrow(new RuntimeException("offline"));assertEquals(ApplicationFailure.Kind.UNAVAILABLE,assertThrows(ApplicationFailure.class,()->s.exists(id)).kind());}
 @Test void uploadErrorsReachExistingCompensationBoundary(){var s=storage();doThrow(new RuntimeException("offline")).when(blob).upload(any(BinaryData.class),eq(false));assertThrows(IOException.class,()->s.write(id,new byte[]{1}));}
 @Test void objectIdentifiersCannotEscapeTheNamespace(){var s=storage();assertThrows(IllegalArgumentException.class,()->s.read("../other"));verifyNoInteractions(blob);}
 @Test void cloudProfileRejectsStorageKeys(){new ApplicationContextRunner().withUserConfiguration(AzureBlobStorageConfiguration.class).withPropertyValues("spring.profiles.active=azure","evidence.storage.provider=azure","evidence.azure.connection-string=not-a-cloud-credential").run(context->assertNotNull(context.getStartupFailure()));}
}
