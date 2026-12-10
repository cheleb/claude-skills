# AGENTS.md - {{name}}

Full-stack Scala 3 application: ZIO + Tapir server, Scala.js client, one sbt build. Base package: `{{package}}`.

## Build & test

| Command | Description |
|---|---|
| `sbt compile` | Compile all modules |
| `sbt test` | Run all tests |
| `sbt server/test` | Server tests only |
| `sbt "server/testOnly {{package}}.SomeSpec"` | A single suite |
| `sbt client/fastLinkJS` | Link the Scala.js client |
| `sbt scalafmtAll` / `sbt scalafmtCheckAll` | Format / check formatting |
| `sbt scalafix` | OrganizeImports, RemoveUnused |
| `./init.sh` | Generate `scripts-managed/` (sbt-fullstack-js) and install node modules |

Dev mode: `./scripts-managed/serverRun.sh`, `./scripts-managed/npmDev.sh`, `./scripts-managed/fastLink.sh` (Vite on :5173, server on :8080, Swagger on :8080/docs).
//@if magnum
PostgreSQL: `docker compose up -d`.
//@end

## Modules (sbt ids)

| sbt id | Folder | Content |
|---|---|---|
| `domain` (`domainJVM`, `domainJS`) | `modules/domain` | Pure domain model, cross-compiled |
| `shared` (`sharedJVM`, `sharedJS`) | `modules/shared` | Tapir endpoint definitions, views (JSON), errors |
//@if backendDomain
| `domainBackend` | `modules/backend/domain` | Ports: traits implemented by adapters |
//@end
//@if magnum
| `persistenceMagnum` | `modules/backend/persistence/magnum` | ZIO-Magnum adapters |
//@end
| `server` | `modules/backend/server` | Controllers, services, config, `Main.scala` |
| `client` | `modules/client` | Scala.js app, bundled by Vite |

All versions and dependencies live in `project/Dependencies.scala`.

## Code style

- Scala 3, significant indentation, `end` markers for long blocks. Max line width 120.
- Dependency injection with ZLayer: `trait FooService`, `class FooServiceLive private (...)`, `object FooServiceLive { val layer = ZLayer.derive[FooServiceLive] }`.
- JSON with zio-json (`derives JsonCodec`), Tapir schemas with `derives Schema`.
//@if magnum
- Entity <-> domain mapping with Chimney (`transformInto[...]`).
//@end
- Only comment non-obvious code.

## Recipes

### Add an endpoint

//@if tapir
1. Declare it in `shared` (`object FooEndpoint extends BaseEndpoint`), starting from `baseEndpoint` (public) or `baseSecuredEndpoint` (JWT).
2. Implement it in the server: `class FooController private (...) extends BaseController[ZioStreams]` (or `SecuredBaseController` for secured endpoints), with `serverLogic` / `zServerLogic` / `zServerAuthenticatedLogic`.
3. Register the controller in `http/HttpApi.scala` (`makeControllers`), and provide the layers it needs in `resolvedEndpoints`.
4. Call it from the client: `FooEndpoint.bar(payload).emit(eventBus)` (imports `dev.cheleb.ziotapir.*` and `dev.cheleb.ziotapir.laminar.*`).
5. Map new exceptions to HTTP status codes in `shared/.../domain/errors/HttpError.scala`.
//@else
1. Declare it in `shared` with Tapir (`endpoint.get.in("api" / "foo")...`).
2. Add its server logic in the server and append it to `HttpApi.resolvedEndpoints`.
//@end
//@if magnum

### Add a table
//@if todo

The `Todo` example (`todos` table, `TodoPersistencePort`, `TodoMagnumPersistenceAdapterLive`, `TodoService`, `TodoController`, `TodoEndpoint`) shows every step below. Copy it, or delete it once you have your own entities.
//@end

1. New Flyway migration: `modules/backend/server/src/main/resources/db/migration/V00N__description.sql`.
2. Domain model in `modules/domain`, port (trait) in `modules/backend/domain`.
3. Entities (`@Table(PostgresDbType, SqlNameMapper.CamelToSnakeCase)`, `derives DbCodec`) and adapter in `modules/backend/persistence/magnum`, exposed as `val layer`.
4. Provide the adapter layer in `HttpApi.resolvedEndpoints`.
//@end
//@if laminar

### Add a page

1. Create a Laminar component (`object FooPage { def apply(): HtmlElement = ... }`) under `modules/client/src/main/scala/{{packagePath}}/app`.
2. Add a route in `app/Router.scala`; link to it with `a(href := "/foo", ...)`.
//@if auth
3. For pages reserved to logged-in users, extend `SecuredContent[UserToken]` (see `auth/ProfilePage.scala`).
//@end
//@end
