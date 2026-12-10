//@when forms
package {{package}}.app

import dev.cheleb.scalamigen.*
//@if ui5
import dev.cheleb.scalamigen.ui5.UI5WidgetFactory
//@elif webawesome
import dev.cheleb.scalamigen.webawesome.WebAwesomeWidgetFactory
//@end
//@if auth
import dev.cheleb.ziotapir.laminar.*
import {{package}}.auth.UserToken
import {{package}}.user.Password
//@end

//@if ui5
given WidgetFactory = UI5WidgetFactory
//@elif webawesome
given WidgetFactory = WebAwesomeWidgetFactory
//@else
given WidgetFactory = LaminarWidgetFactory
//@end
//@if auth

given Form[Password] = secretForm(Password(_))

/**
 * The logged-in user, persisted in local storage.
 */
given session: LaminarSession[UserToken] = LaminarSessionLive[UserToken]
//@end
