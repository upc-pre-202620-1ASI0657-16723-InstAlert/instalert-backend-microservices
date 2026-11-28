package com.instalert_backend.communities.application.ports;

public interface EmergencyStateClient {
  Object activeAlerts(String owner);
}
