package com.instalert_backend.incidents.infrastructure.storage;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.*;
import com.azure.storage.common.policy.*;
import com.instalert_backend.incidents.application.ports.EvidenceStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

@Configuration
@ConditionalOnProperty(name="evidence.storage.provider",havingValue="azure")
public class AzureBlobStorageConfiguration {
 @Bean(name="azureBlob") org.springframework.boot.actuate.health.HealthIndicator azureBlobHealth(EvidenceStorage storage) {
   return () -> { try { ((AzureBlobEvidenceStorage)storage).checkConnection(); return org.springframework.boot.actuate.health.Health.up().build(); }
     catch(RuntimeException unavailable) { return org.springframework.boot.actuate.health.Health.down().build(); } };
 }
 @Bean EvidenceStorage azureEvidenceStorage(
   @Value("${evidence.azure.endpoint:}") String endpoint,
   @Value("${evidence.azure.container:incident-evidence}") String container,
   @Value("${evidence.azure.prefix:incidents}") String prefix,
   @Value("${evidence.azure.connection-string:}") String connection,
   @Value("${evidence.azure.create-container:false}") boolean create,
   Environment environment) {
   var http=new com.azure.core.http.jdk.httpclient.JdkHttpClientBuilder().connectionTimeout(java.time.Duration.ofSeconds(2)).responseTimeout(java.time.Duration.ofSeconds(3)).readTimeout(java.time.Duration.ofSeconds(3)).writeTimeout(java.time.Duration.ofSeconds(3)).build();
   var builder=new BlobServiceClientBuilder().httpClient(http).retryOptions(new RequestRetryOptions(RetryPolicyType.EXPONENTIAL,1,3,1L,1L,null));
   boolean cloud=java.util.Arrays.asList(environment.getActiveProfiles()).contains("azure");
   if (!connection.isBlank()) {
     if(cloud)throw new IllegalStateException("Azure profile requires managed identity, not storage keys");
     builder.connectionString(connection);
   } else {
     if(!endpoint.startsWith("https://"))throw new IllegalStateException("Managed identity Blob endpoint must use HTTPS");
     builder.endpoint(endpoint).credential(new DefaultAzureCredentialBuilder().httpClient(http).build());
   }
   var client=builder.buildClient().getBlobContainerClient(container);
   if(create)client.createIfNotExists();
   return new AzureBlobEvidenceStorage(client,prefix);
 }
}
