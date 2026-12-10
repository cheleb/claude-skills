# {{name}}

Full-stack Scala 3 application: ZIO + Tapir on the JVM, Scala.js in the browser, one sbt build.

## Stack

- **Server:** ZIO, zio-http, Tapir (OpenAPI docs at `/docs`), zio-config, zio-logging
//@if tapir
- **API:** [zio-laminar-tapir](https://github.com/cheleb/zio-laminar-tapir): endpoints are declared once in `shared` and called type-safely from the client
//@end
//@if magnum
- **Database:** PostgreSQL, [ZIO-Magnum](https://github.com/cheleb/zio-magnum), Flyway migrations, Chimney
//@end
//@if auth
- **Auth:** signup / login with PBKDF2-hashed passwords, JWT bearer tokens, secured endpoints and pages
//@end
//@if otel
- **Observability:** OpenTelemetry tracing and metrics (ZIO, Tapir, Magnum)
//@end
//@if laminar
- **Client:** Scala.js, [Laminar](https://laminar.dev), [frontroute](https://frontroute.dev)
//@else
- **Client:** Scala.js with scala-js-dom
//@end
//@if ui5
- **UI components:** [UI5 Web Components](https://github.com/sherpal/LaminarSAPUI5Bindings), forms derived from case classes with [laminar-form-derivation](https://github.com/cheleb/laminar-form-derivation)
//@elif webawesome
- **UI components:** [WebAwesome](https://github.com/nguyenyou/webawesome-laminar), forms derived from case classes with [laminar-form-derivation](https://github.com/cheleb/laminar-form-derivation)
//@elif auth
- **Forms:** derived from case classes with [laminar-form-derivation](https://github.com/cheleb/laminar-form-derivation)
//@end
//@if threejs
- **3D:** Three.js through the [threesjs](https://github.com/cheleb/ThreeScalaJS) facade
//@end
- **Build:** sbt, [sbt-fullstack-js](https://github.com/cheleb/sbt-fullstack-js), Vite, bun
//@if docker
- **Packaging:** Docker image with sbt-native-packager
//@end

## Layout

```
modules/
  domain/                 # Pure domain model (Scala JVM + JS)
  shared/                 # Endpoints, views, errors shared by server and client (JVM + JS)
  backend/
//@if backendDomain
    domain/               # Ports: traits the persistence adapters implement
//@end
//@if magnum
    persistence/magnum/   # ZIO-Magnum adapters (PostgreSQL)
//@end
    server/               # HTTP server: controllers, services, config, Main
  client/                 # Scala.js app + Vite (index.html, main.js, vite.config.js)
project/
  Dependencies.scala      # All library versions and dependencies
  DeploymentSettings.scala
```

## Prerequisites

- JDK 21+
- [sbt](https://www.scala-sbt.org/)
- [scala-cli](https://scala-cli.virtuslab.org/) (runs `scripts-managed/setup.sc`)
- [bun](https://bun.sh/) (installs the client's npm packages, runs Vite)
//@if magnum
- Docker (PostgreSQL via `docker compose`)
//@end

## Getting started

```bash
./init.sh            # once: generates scripts-managed/ and installs node modules
```

### Development mode (hot reload)

With VS Code, opening the folder runs the "Start dev environment" task. Otherwise, start these in separate terminals:

```bash
//@if magnum
docker compose up                     # PostgreSQL
//@end
./scripts-managed/serverRun.sh       # server, restarted on change (http://localhost:8080)
./scripts-managed/npmDev.sh          # Vite dev server (http://localhost:5173)
./scripts-managed/fastLink.sh        # recompiles the Scala.js client on change
```

Open http://localhost:5173. The API documentation is at http://localhost:8080/docs.

### Production-like run

```bash
./scripts-managed/fullstackRun.sh    # bundles the client into the server and runs it on :8080
```
//@if docker

### Docker image

```bash
./scripts-managed/dockerPublishLocal.sh   # builds {{projectId}}:<version> into the local Docker daemon
```

`DOCKER_USERNAME` and `DOCKER_REGISTRY` customize the image name for `dockerPublish.sh`.
//@end

## Build & test

| Command | Description |
|---|---|
| `sbt compile` | Compile everything |
| `sbt test` | Run all tests |
| `sbt server/run` | Run the server |
| `sbt client/fastLinkJS` | Compile the client to JavaScript |
| `sbt scalafmtAll` | Format |
| `sbt "scalafix --check"` | Check imports / unused code |

## Configuration

`modules/backend/server/src/main/resources/application.conf`, overridable with environment variables:

| Variable | Default |
|---|---|
| `SERVER_PORT` | `8080` |
//@if magnum
| `DATABASE_JDBC_URL` | `jdbc:postgresql://localhost:5432/{{dbName}}` |
| `DATABASE_USER` / `DATABASE_PASSWORD` | `docker` / `docker` |
//@end
//@if auth
| `JWT_SECRET` | development value: **set it in production** |
| `JWT_TTL` | `30 days` |
//@end
