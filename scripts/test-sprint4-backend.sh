#!/bin/sh
# Run inside maven:3.9-eclipse-temurin-21 with repository mounted at /workspace.
set -eu
mvn -B -ntp -f libraries/microservice-chassis/pom.xml install
for service in ms-account ms-emergencies ms-incidents ms-communities api-gateway; do
  mvn -B -ntp -f "services/$service/pom.xml" verify
done
