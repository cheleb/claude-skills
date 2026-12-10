//@if docker
import com.typesafe.sbt.packager.docker.DockerPlugin.autoImport.*
import com.typesafe.sbt.packager.Keys.packageName

import sbt.*
import sbt.Keys.*

//@end
object DeploymentSettings {

  //
  // Build mode, from the MOD environment variable:
  // - dev (default): ESModule, small modules, fast reload with Vite
  // - ESModule:      production bundle
  //
  val mode: String = sys.env.getOrElse("MOD", "dev")
//@if docker

  lazy val dockerSettings: Seq[Setting[?]] = Seq(
    Docker / packageName := "{{projectId}}",
    Docker / dockerUsername := sys.env.get("DOCKER_USERNAME"),
    Docker / dockerRepository := sys.env.get("DOCKER_REGISTRY"),
    dockerBaseImage := "{{o.dockerBaseImage}}",
    dockerUpdateLatest := true,
    dockerExposedPorts := Seq(8080)
  )
//@end
}
