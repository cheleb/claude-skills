//@when auth
package {{package}}.app.auth

import com.raquo.laminar.api.L.*
import com.raquo.laminar.nodes.ReactiveHtmlElement
import dev.cheleb.ziotapir.*
import dev.cheleb.ziotapir.laminar.*
import {{package}}.app.given
import {{package}}.auth.UserToken
import {{package}}.user.*
import org.scalajs.dom.HTMLDivElement
import org.scalajs.dom.HTMLElement

/**
 * Only rendered when a user is logged in; calls a secured endpoint (the JWT is
 * sent automatically).
 */
object ProfilePage extends SecuredContent[UserToken]:

  private val userBus = EventBus[UserView]()

  override protected def notlogged: ReactiveHtmlElement[HTMLElement] =
    div(cls := "panel", "Please ", a(href := "/login", "log in"), ".")

  override protected def init: Unit =
    UserEndpoint.profile(()).emit(userBus)

  override protected def securedContent(userToken: UserToken): ReactiveHtmlElement[HTMLDivElement] =
    div(
      cls := "panel",
      h1("Profile"),
      child <-- userBus.events.map { user =>
        div(
          p(s"First name: ${user.firstname}"),
          p(s"Last name: ${user.lastname}"),
          p(s"Email: ${user.email}"),
          p(s"Member since: ${user.creationDate.toLocalDate}")
        )
      }
    )
