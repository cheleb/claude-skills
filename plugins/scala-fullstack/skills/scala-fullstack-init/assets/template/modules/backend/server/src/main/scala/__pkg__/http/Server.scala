package {{package}}.http

//@if magnum
import com.augustnagro.magnum.ziomagnum.Slf4jMagnumLogger
//@end
import {{package}}.config.ServerConfig
//@if magnum
import {{package}}.repository.datasourceLayer
//@end
//@if otel
import sttp.tapir.server.interceptor.metrics.MetricsRequestInterceptor
import sttp.tapir.server.ziopentelemetry.ZIOpenTelemetryTracing
//@end
import sttp.tapir.*
import sttp.tapir.files.*
import sttp.tapir.server.interceptor.cors.CORSInterceptor
import sttp.tapir.server.ziohttp.*
import sttp.tapir.swagger.bundle.SwaggerInterpreter
import zio.*
//@if otel
import zio.telemetry.opentelemetry.tracing.Tracing
//@end

/**
 * Gathers the endpoints of all controllers, adds Swagger (/docs) and the static
 * files of the bundled client, then starts zio-http.
 */
object Server:

  private val staticEndpoints =
    staticResourcesGetServerEndpoint[Task](emptyInput)(getClass.getClassLoader, "public") :: Nil

//@if otel
  private def serverOptions(metricsInterceptor: MetricsRequestInterceptor[Task])(using
    tracing: Tracing
  ): ZioHttpServerOptions[Any] =
    ZioHttpServerOptions.customiseInterceptors
      .prependInterceptor(ZIOpenTelemetryTracing(tracing))
      .appendInterceptor(CORSInterceptor.default)
      .appendInterceptor(metricsInterceptor)
      .options

//@else
  private val serverOptions: ZioHttpServerOptions[Any] =
    ZioHttpServerOptions.customiseInterceptors
      .appendInterceptor(CORSInterceptor.default)
      .options

//@end
  private def serve(options: ZioHttpServerOptions[Any]) =
    for
      config       <- ZIO.service[ServerConfig]
      apiEndpoints <- HttpApi.resolvedEndpoints
      docEndpoints  = SwaggerInterpreter().fromServerEndpoints[Task](apiEndpoints, "{{name}}", "1.0.0")
      _            <- ZIO.logInfo(s"Starting server on http://localhost:${config.port} (API docs: /docs)")
      _            <- zio.http.Server
             .serve(ZioHttpInterpreter(options).toHttp(apiEndpoints ::: docEndpoints ::: staticEndpoints))
             .provideSomeLayer(zio.http.Server.defaultWith(_.binding("0.0.0.0", config.port)))
    yield ()

//@if otel
  def start(metricsInterceptor: MetricsRequestInterceptor[Task]): RIO[Tracing, Unit] =
    ZIO
      .serviceWithZIO[Tracing](tracing => serve(serverOptions(metricsInterceptor)(using tracing)))
      .provideSome[Tracing](
        ServerConfig.layer,
//@if magnum
        datasourceLayer,
        Slf4jMagnumLogger.live()
//@end
      )
//@else
  val start: Task[Unit] =
    serve(serverOptions)
      .provide(
        ServerConfig.layer,
//@if magnum
        datasourceLayer,
        Slf4jMagnumLogger.live()
//@end
      )
//@end
