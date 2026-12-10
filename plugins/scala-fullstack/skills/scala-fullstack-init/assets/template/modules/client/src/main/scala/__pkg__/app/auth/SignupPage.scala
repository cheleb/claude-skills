//@when auth
package {{package}}.app.auth

import com.raquo.laminar.api.L.*
import dev.cheleb.scalamigen.*
import dev.cheleb.ziotapir.*
import dev.cheleb.ziotapir.laminar.*
import {{package}}.app.given
import {{package}}.user.*

object SignupPage:

  def apply(): HtmlElement =
    val signup     = Var(Signup.empty)
    val createdBus = EventBus[UserView]()
    val errorBus   = EventBus[Throwable]()
    div(
      cls := "panel",
      h1("Sign up"),
      signup.asForm,
      children <-- signup.signal.map(_.errorMessages.map(msg => p(cls := "error", msg))),
      button(
        "Create account",
        disabled <-- signup.signal.map(_.errorMessages.nonEmpty),
        onClick --> { _ =>
          UserEndpoint.create(signup.now()).emit(createdBus, errorBus)
        }
      ),
      child.maybe <-- createdBus.events.map(user =>
        Some(p(cls := "success", s"Welcome ${user.firstname}! ", a(href := "/login", "Log in")))
      ),
      child.maybe <-- errorBus.events.map(e => Some(p(cls := "error", e.getMessage())))
    )
