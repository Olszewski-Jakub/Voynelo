# syntax=docker/dockerfile:1.7
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY backend /workspace/backend
COPY config /workspace/config
WORKDIR /workspace/backend
RUN ./gradlew :app:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/backend/app/build/libs/voynelo-backend-*.jar /app/app.jar  # pragma: allowlist secret
COPY config /app/config
ENV VOYNELO_REGION_CONFIG_DIR=/app/config/regions  # pragma: allowlist secret
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
