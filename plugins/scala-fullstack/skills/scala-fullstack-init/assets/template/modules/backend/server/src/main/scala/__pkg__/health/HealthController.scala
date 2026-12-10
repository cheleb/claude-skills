package {{package}}.health

//@if tapir
import dev.cheleb.ziotapir.server.BaseController
//@end
import {{package}}.http.endpoints.HealthEndpoint
//@if tapir
import sttp.capabilities.zio.ZioStreams
//@end
import sttp.tapir.server.ServerEndpoint
import zio.*

//@if tapir
class HealthController private extends BaseController[ZioStreams]:

  private val health: ServerEndpoint[Any, Task] =
    HealthEndpoint.health.serverLogicSuccess[Task](_ => ZIO.succeed("OK"))

  override val routes: List[ServerEndpoint[Any, Task]] = List(health)

object HealthController:
  def makeZIO: UIO[HealthController] = ZIO.succeed(new HealthController)
//@else
object HealthController:

  private val health: ServerEndpoint[Any, Task] =
    HealthEndpoint.health.serverLogicSuccess[Task](_ => ZIO.succeed("OK"))

  val routes: List[ServerEndpoint[Any, Task]] = List(health)
//@end
