import org.portablescala.sbtplatformdeps.PlatformDepsPlugin.autoImport.*

import sbt.*
import sbt.Keys.*

object Dependencies {

  object Versions {
    val zio        = "{{v.zio}}"
    val zioJson    = "{{v.zioJson}}"
    val zioConfig  = "{{v.zioConfig}}"
    val zioLogging = "{{v.zioLogging}}"
    val tapir      = "{{v.tapir}}"
    val munit      = "{{v.munit}}"
    val scalajsDom = "{{v.scalajsDom}}"
//@if tapir
    val zioLaminarTapir = "{{v.zioLaminarTapir}}"
//@end
//@if magnum
    val zioMagnum  = "{{v.zioMagnum}}"
    val chimney    = "{{v.chimney}}"
    val flyway     = "{{v.flyway}}"
    val postgresql = "{{v.postgresql}}"
//@end
//@if auth
    val javaJwt = "{{v.javaJwt}}"
//@end
//@if otel
    val zioOpenTelemetryBootstrap = "{{v.zioOpenTelemetryBootstrap}}"
    val otelRuntimeTelemetry      = "{{v.otelRuntimeTelemetry}}"
//@end
//@if laminar
    val laminar    = "{{v.laminar}}"
    val frontroute = "{{v.frontroute}}"
//@end
//@if forms
    val laminarFormDerivation = "{{v.laminarFormDerivation}}"
//@end
//@if webawesome
    val webawesomeLaminar = "{{v.webawesomeLaminar}}"
//@end
//@if threejs
    val threesjs = "{{v.threesjs}}"
//@end
  }

  val testingDependencies =
    libraryDependencies ++= Seq(
      "dev.zio"       %%% "zio-test"     % Versions.zio   % Test,
      "dev.zio"       %%% "zio-test-sbt" % Versions.zio   % Test,
      "org.scalameta" %%% "munit"        % Versions.munit % Test
    )

  val sharedDependencies =
    libraryDependencies ++= Seq(
      "com.softwaremill.sttp.tapir" %%% "tapir-core"     % Versions.tapir,
      "com.softwaremill.sttp.tapir" %%% "tapir-json-zio" % Versions.tapir,
//@if tapir
      "dev.cheleb"                  %%% "zio-tapir-shared" % Versions.zioLaminarTapir,
//@end
      "dev.zio"                     %%% "zio-json"       % Versions.zioJson
    )
//@if backendDomain

  val domainBackendDependencies =
    libraryDependencies ++= Seq(
      "dev.zio" %% "zio"         % Versions.zio,
      "dev.zio" %% "zio-streams" % Versions.zio
    )
//@end
//@if magnum

  val persistenceMagnumDependencies =
    libraryDependencies ++= Seq(
      "io.scalaland"  %% "chimney"                  % Versions.chimney,
//@if otel
      "dev.cheleb"    %% "zio-magnum-opentelemetry" % Versions.zioMagnum,
//@else
      "dev.cheleb"    %% "zio-magnum"               % Versions.zioMagnum,
//@end
      "org.postgresql" % "postgresql"               % Versions.postgresql
    )
//@end

  val serverDependencies =
    libraryDependencies ++= Seq(
      "com.softwaremill.sttp.tapir" %% "tapir-zio"               % Versions.tapir,
      "com.softwaremill.sttp.tapir" %% "tapir-zio-http-server"   % Versions.tapir,
      "com.softwaremill.sttp.tapir" %% "tapir-json-zio"          % Versions.tapir,
      "com.softwaremill.sttp.tapir" %% "tapir-swagger-ui-bundle" % Versions.tapir,
//@if tapir
      "dev.cheleb"                  %% "zio-tapir-server"        % Versions.zioLaminarTapir,
//@end
      "dev.zio"                     %% "zio-config"                % Versions.zioConfig,
      "dev.zio"                     %% "zio-config-magnolia"       % Versions.zioConfig,
      "dev.zio"                     %% "zio-config-typesafe"       % Versions.zioConfig,
      "dev.zio"                     %% "zio-logging"               % Versions.zioLogging,
      "dev.zio"                     %% "zio-logging-slf4j2-bridge" % Versions.zioLogging,
//@if magnum
      "org.flywaydb"                 % "flyway-core"                % Versions.flyway,
      "org.flywaydb"                 % "flyway-database-postgresql" % Versions.flyway,
//@end
//@if auth
      "com.auth0"                    % "java-jwt"                   % Versions.javaJwt,
//@end
//@if otel
      "dev.cheleb"                      %% "zio-opentelemetry-bootstrap"     % Versions.zioOpenTelemetryBootstrap,
      "com.softwaremill.sttp.tapir"     %% "tapir-zio-opentelemetry"         % Versions.tapir,
      "com.softwaremill.sttp.tapir"     %% "tapir-opentelemetry-metrics"     % Versions.tapir,
      "io.opentelemetry.instrumentation" % "opentelemetry-runtime-telemetry" % Versions.otelRuntimeTelemetry,
//@end
    )

  val clientDependencies =
    libraryDependencies ++= Seq(
//@if laminar
      "com.raquo"     %%% "laminar"    % Versions.laminar,
      "io.frontroute" %%% "frontroute" % Versions.frontroute,
//@end
//@if tapir
      "dev.cheleb" %%% "zio-tapir-laminar" % Versions.zioLaminarTapir,
//@end
//@if ui5
      "dev.cheleb" %%% "laminar-form-derivation-ui5" % Versions.laminarFormDerivation,
//@elif webawesome
      "io.github.nguyenyou" %%% "webawesome-laminar"                 % Versions.webawesomeLaminar,
      "dev.cheleb"          %%% "laminar-form-derivation-webawesome" % Versions.laminarFormDerivation,
//@elif forms
      "dev.cheleb" %%% "laminar-form-derivation" % Versions.laminarFormDerivation,
//@end
//@if webawesome && tapir
      "dev.cheleb" %%% "zio-tapir-laminar-webawesome" % Versions.zioLaminarTapir,
//@end
//@if threejs
      "dev.cheleb" %%% "threesjs" % Versions.threesjs,
//@end
      "org.scala-js" %%% "scalajs-dom" % Versions.scalajsDom
    )
}
