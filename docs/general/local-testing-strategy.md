# Local Testing Strategy

## Purpose

Use local tests to catch regressions without depending on cloud-hosted infrastructure. Docker Compose provides the local Kafka, Redis, and MongoDB dependencies; run the Spring Boot API on the developer machine or from the IDE.

This setup is intended for development and testing only. It does not reproduce cloud networking, managed-service behavior, production security, or production performance.

## Requirements

- Docker Desktop (or Docker Engine) with the Docker Compose plugin
- Java 17, as configured by the project
- The Gradle wrapper included in the repository

Run the Docker commands below from the repository root.

## Start local infrastructure

Start only the dependencies needed for the work in progress:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-kafka.yml up -d
docker compose -f developer-tools/docker-setup/docker-compose-redis.yml up -d
docker compose -f developer-tools/docker-setup/docker-compose-mongodb.yml up -d
```

The Compose files use pinned image versions and named volumes so data survives container restarts and ordinary stops. MongoDB creates the `roommatesDB` database and an application user matching the local application configuration. The MongoDB root credentials are for local container initialization only and can be overridden with `MONGO_ROOT_USERNAME` and `MONGO_ROOT_PASSWORD`.

The local application connects to:

| Dependency | Address |
| --- | --- |
| Kafka | `localhost:9092` |
| Redis | `localhost:6379` |
| MongoDB | `localhost:27017/roommatesDB` |

Wait until each container reports `healthy` before starting tests or the API:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-kafka.yml ps
docker compose -f developer-tools/docker-setup/docker-compose-redis.yml ps
docker compose -f developer-tools/docker-setup/docker-compose-mongodb.yml ps
```

Inspect a dependency's startup output when it is unhealthy:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-kafka.yml logs
```

Replace the Compose file in that command to inspect Redis or MongoDB.

## Run tests and the API

Run the automated test suite:

```shell
./gradlew :roommates-api:test
```

On Windows PowerShell, use:

```powershell
.\gradlew.bat :roommates-api:test
```

Run the API locally from the repository root with `./gradlew :roommates-api:bootRun` (or `.\gradlew.bat :roommates-api:bootRun` in PowerShell), or launch it from the IDE. The default application configuration points to the local dependency ports above.

Use unit and slice tests for logic that does not require infrastructure. Use the local Compose services when testing persistence, cache, or messaging integration. Keep tests repeatable: use dedicated test data and clean up records or keys they create.

## Stop services and clean up data

Stop one dependency while keeping its container and data:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-redis.yml stop
```

Use `start` with the same file to resume it. Stop the API separately from the IDE or the terminal where it is running.

Remove a dependency's containers and network but keep its named data volume:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-redis.yml down
```

To completely reset that dependency's local data, explicitly remove its named volume:

```shell
docker compose -f developer-tools/docker-setup/docker-compose-redis.yml down --volumes
```

Replace the Compose file path to operate on Kafka or MongoDB. Removing volumes permanently deletes that service's local test data.

## Boundaries

- Do not use this local setup with production data or production credentials.
- Passing local integration tests is not a substitute for cloud-environment validation.
- Do not require Docker for unit tests that can run without external services.
