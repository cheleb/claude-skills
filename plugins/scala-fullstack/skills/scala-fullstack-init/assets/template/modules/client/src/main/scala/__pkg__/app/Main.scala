package {{package}}.app

//@if laminar
import com.raquo.laminar.api.L.*
import frontroute.LinkHandler
//@end
import org.scalajs.dom
//@if !laminar
import scala.scalajs.LinkingInfo
//@end

//@if laminar
@main def main(): Unit =
  val app =
    div(
//@if auth
      onMountCallback(_ => session.loadUserState()),
//@end
      Header(),
      Router()
    ).amend(LinkHandler.bind)

  render(dom.document.getElementById("app"), app)
//@else
@main def main(): Unit =
  val container = dom.document.getElementById("app")

  val title = dom.document.createElement("h1")
  title.textContent = "{{name}}"
  container.appendChild(title)

  val status = dom.document.createElement("p")
  status.textContent = "Server health: checking..."
  container.appendChild(status)

  val backend = if LinkingInfo.developmentMode then "http://localhost:8080" else ""
  dom
    .fetch(s"$backend/api/health")
    .`then`[String](_.text())
    .`then`[Unit](text => status.textContent = s"Server health: $text")
//@end
