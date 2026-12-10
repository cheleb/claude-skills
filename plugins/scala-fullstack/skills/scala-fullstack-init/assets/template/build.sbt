import org.scalajs.linker.interface.ModuleSplitStyle

import Dependencies.*
import DeploymentSettings.*

val scala3 = "{{v.scala}}"

name := "{{name}}"

inThisBuild(
  List(
    organization                            := "{{organization}}",
    scalaVersion                            := scala3,
    dependencyOverrides += "org.scala-lang" %% "scala3-library" % scala3, // Scala.js workaround
    semanticdbEnabled                       := true,
    semanticdbVersion                       := scalafixSemanticdb.revision,
    fullstackJsProject                      := client,
    fullstackJvmProject                     := Some(server),
    scalacOptions ++= Seq(
      "-deprecation",
      "-feature",
      "-unchecked",
      "-Wunused:all"
    ),
    run / fork := true,
    testFrameworks += new TestFramework("zio.test.sbt.ZTestFramework")
  )
)

//@if !magnum
// No database in this project: drop the docker-compose step from the managed run script.
ThisBuild / fullstackScriptsTemplates ~= (_.map { case (script, body) =>
  script -> body.replace("docker-compose up -d\n", "")
})

//@end
lazy val root = project
  .in(file("."))
  .aggregate(
    backend,
    domain.js,
    domain.jvm,
    shared.js,
    shared.jvm,
    client
  )
  .disablePlugins(RevolverPlugin)
  .settings(
    publish / skip := true
  )

//
// Pure domain model, shared by the backend and the client (JVM + JS).
//
lazy val domain = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("modules/domain"))
  .settings(
    publish / skip := true
  )

//
// Code shared between server and client: endpoints, views, errors.
//
lazy val shared = crossProject(JSPlatform, JVMPlatform)
  .crossType(CrossType.Pure)
  .in(file("modules/shared"))
  .dependsOn(domain)
  .enablePlugins(BuildInfoPlugin)
  .settings(
    buildInfoKeys    := Seq[BuildInfoKey](name, version, scalaVersion, sbtVersion),
    buildInfoPackage := "{{package}}",
    sharedDependencies,
    testingDependencies,
    publish / skip := true
  )

//@if backendDomain
//
// Backend domain: ports (traits) implemented by the persistence adapters.
//
lazy val domainBackend = project
  .in(file("modules/backend/domain"))
  .dependsOn(domain.jvm)
  .settings(
    domainBackendDependencies,
    publish / skip := true
  )

//@end
//@if magnum
//
// Persistence adapters implemented with ZIO-Magnum.
//
lazy val persistenceMagnum = project
  .in(file("modules/backend/persistence/magnum"))
  .dependsOn(domainBackend)
  .settings(
    persistenceMagnumDependencies,
    publish / skip := true
  )

//@end
//
// HTTP server: controllers, services, configuration.
//
lazy val server = project
  .in(file("modules/backend/server"))
//@if docker
  .enablePlugins(FullstackPlugin, JavaAppPackaging, DockerPlugin, AshScriptPlugin)
  .settings(dockerSettings)
//@else
  .enablePlugins(FullstackPlugin, JavaAppPackaging)
//@end
  .dependsOn(shared.jvm)
//@if backendDomain
  .dependsOn(domainBackend)
//@end
//@if magnum
  .dependsOn(persistenceMagnum)
//@end
  .settings(
    fork := true,
    serverDependencies,
    testingDependencies,
    publish / skip := true
  )

lazy val backend = project
  .in(file("modules/backend"))
  .aggregate(
//@if backendDomain
    domainBackend,
//@end
//@if magnum
    persistenceMagnum,
//@end
    server
  )
  .disablePlugins(RevolverPlugin)
  .settings(
    publish / skip := true
  )

//
// Scala.js client, bundled by Vite (see modules/client/vite.config.js).
//
lazy val client = project
  .in(file("modules/client"))
  .enablePlugins(ScalaJSPlugin)
  .disablePlugins(RevolverPlugin)
  .dependsOn(shared.js)
  .settings(
    scalaJSUseMainModuleInitializer := true,
    scalaJSLinkerConfig ~= { config =>
      mode match {
        case "ESModule" =>
          config.withModuleKind(ModuleKind.ESModule)
        case _ =>
          config
            .withModuleKind(ModuleKind.ESModule)
            .withSourceMap(false)
            .withModuleSplitStyle(ModuleSplitStyle.SmallModulesFor(List("{{package}}")))
      }
    },
    clientDependencies,
    publish / skip := true
  )

Test / fork := false
