package com.instalert_backend.communities.infrastructure.clients;

import com.instalert.chassis.*;
import com.instalert_backend.communities.application.ports.EmergencyStateClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class HttpEmergencyStateClient implements EmergencyStateClient {
  private final RestClient client;
  private final String key;
  private final ResilientExecutor resilience;

  public HttpEmergencyStateClient(
      @Value("${emergencies.service.url}") String url,
      @Value("${notifications.internal-key}") String key,
      @Value("${chassis.monitoring.failure-threshold:3}") int threshold,
      @Value("${chassis.monitoring.cooldown-ms:2000}") long cooldown,
      @Value("${chassis.monitoring.max-concurrency:8}") int concurrency) {
    this.key = key;
    resilience = new ResilientExecutor(threshold, Duration.ofMillis(cooldown), concurrency);
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(2000);
    factory.setReadTimeout(3000);
    client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
  }

  public Object activeAlerts(String owner) {
    if (key.length() < 32)
      throw new ApplicationFailure(
          ApplicationFailure.Kind.UNAVAILABLE, "Monitoring credential unavailable");
    try {
      return resilience.execute(
          () ->
              client
                  .get()
                  .uri("/api/v1/emergencies/internal/monitoring/" + owner)
                  .header("X-Notification-Key", key)
                  .retrieve()
                  .body(Object.class),
          error -> !(error instanceof org.springframework.web.client.HttpClientErrorException));
    } catch (Exception error) {
      throw new ApplicationFailure(
          ApplicationFailure.Kind.UNAVAILABLE, "Emergency state unavailable");
    }
  }
}
