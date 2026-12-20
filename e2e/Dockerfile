# E2E test runner: JDK 21 + headless Chromium with the chromedriver of the same Debian release.
# Debian, not Ubuntu: on Ubuntu the chromium package is a snap stub that does not work in a container.
FROM debian:trixie-slim

RUN apt-get update \
    && apt-get install -y --no-install-recommends \
        openjdk-21-jdk-headless chromium chromium-driver \
        ca-certificates curl fonts-dejavu-core \
    && rm -rf /var/lib/apt/lists/*

# Browser and driver come from apt; SE_OFFLINE keeps Selenium Manager from downloading anything.
ENV BROWSER_BINARY=/usr/bin/chromium \
    BROWSER_DRIVER=/usr/bin/chromedriver \
    SE_OFFLINE=true

WORKDIR /e2e
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
COPY run-tests.sh ./
RUN chmod +x run-tests.sh

ENTRYPOINT ["./run-tests.sh"]
