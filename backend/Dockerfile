# syntax=docker/dockerfile:1.7
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY backend /workspace/backend # pragma: allowlist secret
COPY config /workspace/config # pragma: allowlist secret
COPY fixtures /workspace/fixtures # pragma: allowlist secret
WORKDIR /workspace/backend
RUN ./gradlew :app:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /app --shell /usr/sbin/nologin app
COPY --from=build /workspace/backend/app/build/libs/app.jar /app/app.jar # pragma: allowlist secret
COPY config /app/config # pragma: allowlist secret
COPY --from=build /workspace/fixtures /app/fixtures # pragma: allowlist secret
RUN chown -R app:app /app
# Default region-config-dir is relative config/regions under WORKDIR=/app.
USER app
EXPOSE 8080 # pragma: allowlist secret
ENTRYPOINT ["java","-jar","/app/app.jar"]
