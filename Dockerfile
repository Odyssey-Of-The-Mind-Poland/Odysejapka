FROM eclipse-temurin:25-jre
# The compose healthcheck uses curl, which the base image does not ship.
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
ARG JAR_FILE=target/*.jar
# Commit SHA from CI becomes the Sentry release (read from SENTRY_RELEASE).
ARG GIT_SHA=
ENV SENTRY_RELEASE=$GIT_SHA
COPY build/libs/Odysejapka-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java","--enable-native-access=ALL-UNNAMED","-jar","/app.jar"]