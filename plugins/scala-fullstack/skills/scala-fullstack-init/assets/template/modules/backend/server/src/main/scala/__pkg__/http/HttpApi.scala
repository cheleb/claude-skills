package {{package}}.http

//@if magnum
import com.augustnagro.magnum.SqlLogger
//@end
//@if tapir
import dev.cheleb.ziotapir.server.*
//@end
//@if auth
import {{package}}.auth.*
//@end
//@if auth && magnum
import {{package}}.backend.magnum.UserMagnumPersistenceAdapterLive
//@end
//@if todo
import {{package}}.backend.magnum.TodoMagnumPersistenceAdapterLive
//@end
import {{package}}.health.HealthController
//@if todo
import {{package}}.todo.*
//@end
//@if auth
import {{package}}.user.*
//@end
import sttp.capabilities.zio.ZioStreams
import sttp.tapir.server.ServerEndpoint
import zio.*

//@if magnum
import javax.sql.DataSource

//@end
//@if tapir
//@if auth
type Deps = UserService & JWTService
//@elif todo
type Deps = TodoService
//@else
type Deps = Any
//@end

/**
 * Register new controllers in `makeControllers`, and the layers they need in
 * `resolvedEndpoints`.
 */
object HttpApi extends Routes[Deps]:

  type STREAMS = ZioStreams

  protected val makeControllers: ZIO[Deps, Nothing, List[BaseController[ZioStreams]]] =
    for
      health <- HealthController.makeZIO
//@if auth
      users  <- UserController.makeZIO
//@end
//@if todo
      todos  <- TodoController.makeZIO
//@end
    yield List(
      health,
//@if auth
      users
//@end
//@if todo
      todos
//@end
    )

//@if magnum
  def resolvedEndpoints: RIO[DataSource & SqlLogger, List[ServerEndpoint[ZioStreams, Task]]] =
//@else
  def resolvedEndpoints: Task[List[ServerEndpoint[ZioStreams, Task]]] =
//@end
//@if auth && magnum
    endpoints.provideSome[DataSource & SqlLogger](
      UserServiceLive.layer,
      JWTServiceLive.configuredLayer,
      UserMagnumPersistenceAdapterLive.layer
    )
//@elif auth
    endpoints.provide(
      UserServiceLive.layer,
      JWTServiceLive.configuredLayer,
      InMemoryUserPersistence.layer
    )
//@elif todo
    endpoints.provideSome[DataSource & SqlLogger](
      TodoServiceLive.layer,
      TodoMagnumPersistenceAdapterLive.layer
    )
//@else
    endpoints
//@end
//@else
/**
 * Add the server endpoints of new controllers to `resolvedEndpoints`.
 */
object HttpApi:

//@if todo
  def resolvedEndpoints: RIO[DataSource & SqlLogger, List[ServerEndpoint[ZioStreams, Task]]] =
    ZIO
      .serviceWith[TodoService](todos => HealthController.routes ++ TodoController.routes(todos))
      .provideSome[DataSource & SqlLogger](
        TodoServiceLive.layer,
        TodoMagnumPersistenceAdapterLive.layer
      )
//@elif magnum
  def resolvedEndpoints: RIO[DataSource & SqlLogger, List[ServerEndpoint[ZioStreams, Task]]] =
    ZIO.succeed(HealthController.routes)
//@else
  def resolvedEndpoints: Task[List[ServerEndpoint[ZioStreams, Task]]] =
    ZIO.succeed(HealthController.routes)
//@end
//@end
