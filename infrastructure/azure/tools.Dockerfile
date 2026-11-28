FROM maven:3.9-eclipse-temurin-21
RUN apt-get update && apt-get install -y --no-install-recommends python3 && rm -rf /var/lib/apt/lists/*
ARG BICEP_VERSION=v0.49.2
ARG BICEP_SHA256=0ab9de90c2493f206f8281bae74f9ee2d5ed3605548dab1adf41fef185e1f7c5
RUN curl -fsSL "https://github.com/Azure/bicep/releases/download/${BICEP_VERSION}/bicep-linux-x64" -o /usr/local/bin/bicep && echo "${BICEP_SHA256}  /usr/local/bin/bicep" | sha256sum --check && chmod +x /usr/local/bin/bicep
ENV DOTNET_SYSTEM_GLOBALIZATION_INVARIANT=1
WORKDIR /workspace

ARG ACTIONLINT_VERSION=1.7.12
ARG ACTIONLINT_SHA256=8aca8db96f1b94770f1b0d72b6dddcb1ebb8123cb3712530b08cc387b349a3d8
RUN curl -fsSL "https://github.com/rhysd/actionlint/releases/download/v${ACTIONLINT_VERSION}/actionlint_${ACTIONLINT_VERSION}_linux_amd64.tar.gz" -o /tmp/actionlint.tar.gz && echo "${ACTIONLINT_SHA256}  /tmp/actionlint.tar.gz" | sha256sum --check && tar -xzf /tmp/actionlint.tar.gz -C /usr/local/bin actionlint && rm /tmp/actionlint.tar.gz
