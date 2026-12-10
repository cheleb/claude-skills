package {{package}}.http.endpoints

//@if tapir
import {{package}}.BaseEndpoint
//@end
import sttp.tapir.*

//@if tapir
object HealthEndpoint extends BaseEndpoint:

  val health: PublicEndpoint[Unit, Throwable, String, Any] = baseEndpoint
    .tag("health")
    .name("health")
    .get
    .in("health")
    .out(stringBody)
    .description("Health check")
//@else
object HealthEndpoint:

  val health: PublicEndpoint[Unit, Unit, String, Any] = endpoint
    .tag("health")
    .name("health")
    .get
    .in("api" / "health")
    .out(stringBody)
    .description("Health check")
//@end
