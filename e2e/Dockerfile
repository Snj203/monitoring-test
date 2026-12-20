# E2E test runner: JDK 21 + Maven wrapper. The browser runs in the selenium/standalone-chrome
# container of the e2e stack (docker-compose.e2e.yml), not here.
FROM eclipse-temurin:21-jdk

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /e2e
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B test-compile
COPY run-tests.sh ./
RUN chmod +x run-tests.sh

ENTRYPOINT ["./run-tests.sh"]
