# Features: what gets generated

Paths are relative to the generated project. `<pkg>` is the base package path (e.g. `com/acme/todo`).

## Always generated (core)

| Path | Purpose |
|---|---|
| `build.sbt` | Modules `domain` (cross, pure), `shared` (cross, BuildInfo), `server`, `client`, aggregates `backend` and `root`. Scala.js linker: ESModule, `SmallModulesFor(<package>)` in dev |
| `project/Dependencies.scala` | All versions and dependency groups (`sharedDependencies`, `serverDependencies`, `clientDependencies`, ...) |
| `project/DeploymentSettings.scala` | `MOD` build mode (dev / ESModule), Docker settings with `docker` |
| `project/plugins.sbt` | scalajs, crossproject, scalafmt, scalafix, buildinfo, native-packager, sbt-fullstack-js, revolver |
| `init.sh`, `.vscode/tasks.json` | Run `sbt fullstackInit` + `scripts-managed/setup.sc`, then start server / Vite / fastLink in parallel |
| `modules/shared/.../http/endpoints/HealthEndpoint.scala` | `GET /api/health` |
| `modules/backend/server/.../Main.scala` | `HttpServer` (ZIOAppDefault, or ZIOpenTelemetryAppDefault with `otel`) |
| `modules/backend/server/.../http/Server.scala` | zio-http + Tapir interpreter, CORS, Swagger at `/docs`, static files from classpath `public/` |
| `modules/backend/server/.../http/HttpApi.scala` | Gathers controllers' endpoints and provides their layers |
| `modules/backend/server/.../config/*` | zio-config + Typesafe config loader, `ServerConfig` |
| `modules/client/{index.html,main.js,vite.config.js,package.json}` | Vite + `@scala-js/vite-plugin-scalajs` (`cwd: "../.."`, `projectID: "client"`) |
| `modules/client/.../app/Main.scala` | `@main` entry point rendering into `#app` |
| `README.md`, `AGENTS.md`, `.scalafmt.conf`, `.scalafix.conf`, `.gitignore` | Docs and tooling |

Without `magnum`, build.sbt rewrites sbt-fullstack-js's `fullstackRun.sh` template to drop its `docker-compose up -d` step, since there is no compose file.

## laminar

Laminar + frontroute. `app/Router.scala` (routes, 404), `app/Header.scala` (nav bar), `app/HomePage.scala` (server health check, through `FetchStream` without `tapir`). Without `laminar`, `Main.scala` uses scala-js-dom and `fetch` directly.

## ui5 / webawesome (mutually exclusive)

- `ui5`: `laminar-form-derivation-ui5` (pulls the UI5 Laminar bindings), npm `@ui5/webcomponents*`.
- `webawesome`: `webawesome-laminar` + `laminar-form-derivation-webawesome`, npm `@awesome.me/webawesome`, CSS imported in `main.js`. With `tapir`, also `zio-tapir-laminar-webawesome` (ZButton...).
- Both: `app/package.scala` defines the `given WidgetFactory`, and `app/FormDemo.scala` shows a form derived from a case class.

## tapir (zio-tapir-laminar)

- shared: `BaseEndpoint` (`/api` prefix, `baseSecuredEndpoint` with bearer auth), `domain/errors/{HttpError,ApplicationException}` (exceptions to status codes).
- server: `zio-tapir-server`. `HttpApi extends Routes[Deps]` with `makeControllers`, `HealthController extends BaseController[ZioStreams]`.
- client: `zio-tapir-laminar`. `HealthEndpoint.health(()).emit(bus)` on the home page.

## magnum (zio-magnum)

- `modules/backend/domain` (`domainBackend`): ports.
- `modules/backend/persistence/magnum` (`persistenceMagnum`): `UUIDMapper` (DbCodec for opaque UUID ids) and adapters.
- server: `config/DatabaseConfig`, `repository/Repository.scala` (Hikari `datasourceLayer`), `service/FlywayService` (migrations at startup), `db/migration/V001__init.sql`, `application.conf` `db` block, `Slf4jMagnumLogger` provided by `Server`.
- `docker-compose.yml` with PostgreSQL (user/password `docker`, database `<project_id>`).
- Without `auth`: a `Todo` example that goes through every layer, so the wiring is visible and easy to copy: `domain/todo/Todo.scala`, `TodoPersistencePort`, `TodoMagnumPersistenceAdapterLive` (Repo + `sql"..."`), `todos` table in `V001__init.sql`, `TodoService`, `TodoController`, and `TodoEndpoint` in shared (`GET/POST /api/todos`, `PUT /api/todos/{id}`), plus `TodoServiceSpec` with an in-memory port. With `auth`, the users table plays that role instead.

## auth

- domain: `User`, `NewUser`, `UserID` (principal).
- shared: `Signup` (with validation), `UserView`, `Password` (opaque), `LoginPassword`, `UserToken extends WithToken`, `UserEndpoint` (`POST /api/users`, `POST /api/login`, `GET /api/profile` secured).
- server: `Hasher` (PBKDF2-HMAC-SHA512), `JWTService` (java-jwt, HMAC512, config `jwt`), `UserService`, `UserController extends SecuredBaseController`. Persistence: `UserMagnumPersistenceAdapterLive` + `users` table with `magnum`, otherwise `InMemoryUserPersistence`.
- client: `given session: LaminarSession[UserToken]`, `auth/{LoginPage,SignupPage,ProfilePage}` (forms derived with laminar-form-derivation, `ProfilePage extends SecuredContent`), login/logout links in the header.
- tests: `HasherSpec` (server), `SignupSpec` (shared).

## otel

`zio-opentelemetry-bootstrap` (`HttpServer extends ZIOpenTelemetryAppDefault`), runtime telemetry, Tapir `ZIOpenTelemetryTracing` + OpenTelemetry metrics interceptor. With `magnum`, the adapter module uses `zio-magnum-opentelemetry`. Exporters are configured through the standard `OTEL_*` environment variables.

## docker

`DockerPlugin` + `AshScriptPlugin` on `server`, `dockerSettings` in `DeploymentSettings.scala` (base image from `versions.json` `other.dockerBaseImage`, port 8080, `DOCKER_USERNAME` / `DOCKER_REGISTRY`). Build with `./scripts-managed/dockerPublishLocal.sh` (bundles the client first).

## threejs

`dev.cheleb::threesjs` + npm `three`. `app/three/SpinningCube.scala` is shown on the home page.
