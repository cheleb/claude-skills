//@when laminar
package {{package}}.app

import com.raquo.laminar.api.L.*
//@if tapir
import dev.cheleb.ziotapir.*
import dev.cheleb.ziotapir.laminar.*
import {{package}}.http.endpoints.HealthEndpoint
//@else
import scala.scalajs.LinkingInfo
//@end

object HomePage:

  def apply(): HtmlElement =
//@if tapir
    val healthBus = EventBus[String]()
//@end
    div(
      h1("{{name}}"),
      p("Scala 3 full-stack: ZIO + Tapir on the server, Scala.js + Laminar in the browser."),
      div(
        cls := "panel",
        "Server health: ",
//@if tapir
        child.text <-- healthBus.events.toSignal("checking..."),
        onMountCallback(_ => HealthEndpoint.health(()).emit(healthBus))
//@else
        child.text <-- FetchStream.get(s"$backend/api/health").toSignal("checking...")
//@end
      ),
//@if components
      FormDemo(),
//@end
//@if threejs
      three.SpinningCube()
//@end
    )
//@if !tapir

  private def backend = if LinkingInfo.developmentMode then "http://localhost:8080" else ""
//@end
