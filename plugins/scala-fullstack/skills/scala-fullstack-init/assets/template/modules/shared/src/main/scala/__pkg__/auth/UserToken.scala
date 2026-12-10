//@when auth
package {{package}}.auth

import dev.cheleb.ziojwt.WithToken
import {{package}}.domain.user.User
import {{package}}.user.UserView.given
import sttp.tapir.Schema
import zio.json.*

final case class UserToken(
  id: User.Id,
  email: String,
  token: String,
  expiration: Option[Long]
) extends WithToken derives JsonCodec, Schema
