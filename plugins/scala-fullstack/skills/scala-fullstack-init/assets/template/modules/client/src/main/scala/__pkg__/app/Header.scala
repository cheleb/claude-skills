//@when laminar
package {{package}}.app

import com.raquo.laminar.api.L.*

object Header:

  def apply(): HtmlElement =
    headerTag(
      cls := "app-header",
      a(cls := "brand", href := "/", "{{name}}"),
      navTag(
        a(href := "/", "Home"),
//@if auth
        child <-- session(loggedOut)(token =>
          span(
            a(href := "/profile", token.email),
            a(href := "/", "Log out", onClick --> (_ => session.clearUserState()))
          )
        )
//@end
      )
    )
//@if auth

  private def loggedOut =
    span(
      a(href := "/login", "Log in"),
      a(href := "/signup", "Sign up")
    )
//@end
