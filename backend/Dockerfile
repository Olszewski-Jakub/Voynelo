FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY backend /workspace/backend
COPY config /workspace/config
# Copy schedule packs; inline COPY comments are parsed as extra sources by current BuildKit.
RUN --mount=type=bind,source=fixtures,target=/mnt/fixtures cp -a /mnt/fixtures /workspace/fixtures # pragma: allowlist secret
WORKDIR /workspace/backend
RUN ./gradlew :app:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system app \
    && useradd --system --gid app --home-dir /app --shell /usr/sbin/nologin app
COPY --from=build /workspace/backend/app/build/libs/app.jar /app/app.jar
COPY config /app/config
RUN --mount=type=bind,from=build,source=/workspace/fixtures,target=/mnt/fixtures cp -a /mnt/fixtures /app/fixtures # pragma: allowlist secret
RUN mkdir -p /app/data/live-cache && chown -R app:app /app
# Default region-config-dir is relative config/regions under WORKDIR=/app.
USER app
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
