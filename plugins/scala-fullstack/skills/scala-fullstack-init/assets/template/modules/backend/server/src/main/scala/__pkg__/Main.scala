package {{package}}

import {{package}}.http.Server
//@if magnum
import {{package}}.service.FlywayService
//@end
//@if otel
import io.opentelemetry.api.OpenTelemetry
import io.opentelemetry.instrumentation.runtimetelemetry.RuntimeTelemetry
import sttp.tapir.server.interceptor.metrics.MetricsRequestInterceptor
import sttp.tapir.server.metrics.opentelemetry.OpenTelemetryMetrics
import zio.telemetry.opentelemetry.bootstrap.ZIOpenTelemetryAppDefault
//@end
import zio.*
import zio.logging.LogFilter
//@if !otel
import zio.logging.consoleLogger
//@end
import zio.logging.slf4j.bridge.Slf4jBridge

//@if otel
object HttpServer extends ZIOpenTelemetryAppDefault("{{name}}"):

  private val logFilter = LogFilter.LogLevelByNameConfig(
    LogLevel.Info,
    "SLF4J-LOGGER" -> LogLevel.Warning
  )

  override def baseLogLayer: ZLayer[Any, Nothing, Unit] = Slf4jBridge.init(logFilter.toFilter)

  override def run =
    for
      given OpenTelemetry <- ZIO.service[OpenTelemetry]
      _                   <- ZIO.attempt(RuntimeTelemetry.builder(summon[OpenTelemetry]).build()).withFinalizerAuto
//@if magnum
      _                   <- FlywayService.runMigrations
//@end
      _                   <- Server.start(metricsInterceptor())
    yield ()

  private def metricsInterceptor()(using otel: OpenTelemetry): MetricsRequestInterceptor[Task] =
    OpenTelemetryMetrics.default[Task](otel.meterBuilder("tapir").build()).metricsInterceptor()

//@else
object HttpServer extends ZIOAppDefault:

  private val logFilter = LogFilter.LogLevelByNameConfig(
    LogLevel.Info,
    "SLF4J-LOGGER" -> LogLevel.Warning
  )

  override val bootstrap: ZLayer[ZIOAppArgs, Any, Any] =
    Runtime.removeDefaultLoggers >>> consoleLogger() >+> Slf4jBridge.init(logFilter.toFilter)

  override def run =
    for
//@if magnum
      _ <- FlywayService.runMigrations
//@end
      _ <- Server.start
    yield ()

//@end
end HttpServer
