//@when auth
package {{package}}.app.auth

import com.raquo.laminar.api.L.*
import dev.cheleb.scalamigen.*
import dev.cheleb.ziotapir.*
import dev.cheleb.ziotapir.laminar.*
import frontroute.BrowserNavigation
import {{package}}.app.given
import {{package}}.auth.LoginPassword
import {{package}}.user.*
import zio.*
import zio.json.*

object LoginPage:

  def apply(): HtmlElement =
    val credentials = Var(LoginPassword("", Password("")))
    val errorBus    = EventBus[Throwable]()
    div(
      cls := "panel",
      h1("Log in"),
      credentials.asForm,
      button(
        "Log in",
        disabled <-- credentials.signal.map(_.isIncomplete),
        onClick --> { _ =>
          UserEndpoint
            .login(credentials.now())
            .map(token => session.saveToken(token.toJson))
            .tap(_ => ZIO.succeed(BrowserNavigation.pushState(url = "/profile")))
            .run(errorBus)
        }
      ),
      child.maybe <-- errorBus.events.map(e => Some(p(cls := "error", e.getMessage()))),
      p("No account yet? ", a(href := "/signup", "Sign up"))
    )
