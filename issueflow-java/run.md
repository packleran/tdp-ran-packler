# IssueFlow – Setup, Build & Run Guide

## Prerequisites

- **Java 21** (OpenJDK 21 recommended)
- **Maven** (bundled via `mvnw` wrapper – no install needed)
- **Docker** (to run PostgreSQL and Redis)

> On macOS with Homebrew, install Java 21 with:
> ```bash
> brew install openjdk@21
> sudo ln -sfn /opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk /Library/Java/JavaVirtualMachines/openjdk-21.jdk
> export JAVA_HOME=/opt/homebrew/opt/openjdk@21
> ```

---

## 1. Start the Database

```bash
docker compose up -d
```

This starts:
- PostgreSQL on port `5432` (`issueflow` database, `issueflow` username, `issueflow` password)
- Redis on port `6379` for the JWT logout denylist

---

## 2. Build the Project

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./mvnw clean package -DskipTests
```

---

## 3. Run the Application

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./mvnw spring-boot:run
```

Or run the packaged JAR directly:

```bash
java -jar target/issueflow-0.0.1-SNAPSHOT.jar
```

The server starts on **http://localhost:8080**.

---

## 4. Run the Tests

Tests use an **H2 in-memory database** – no Docker required:

```bash
JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./mvnw test
```

---

## 5. Quick Start Example

### Register a user
```bash
curl -X POST http://localhost:8080/users \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","email":"admin@example.com","fullName":"Admin User","password":"secret","role":"ADMIN"}'
```

### Login and get a token
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"secret"}'
```

Use the `accessToken` from the response as a Bearer token for all subsequent requests:
```
Authorization: Bearer <accessToken>
```

---

## 6. Database Schema

Production schema is managed by Flyway migrations under `src/main/resources/db/migration`.
Hibernate runs with `ddl-auto: validate`, so startup fails if the PostgreSQL schema does not match the JPA mappings.

Tests keep using H2 with `ddl-auto: create-drop` and Flyway disabled, so no Docker services are required for `./mvnw test`.

---

## 7. Configuration

Key settings in `src/main/resources/application.yaml`:

| Key | Default | Description |
|-----|---------|-------------|
| `server.port` | `8080` | HTTP port |
| `spring.datasource.url` | `jdbc:postgresql://localhost:5432/issueflow` | Database URL |
| `app.jwt.secret` | (set in yaml) | JWT signing key (min 256-bit) |
| `app.jwt.expiration-ms` | `3600000` | Token lifetime in ms (1 hour) |
