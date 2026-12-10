//@when auth
package {{package}}.domain.user.ports

import {{package}}.domain.user.*
import zio.*

trait UserPersistencePort:
  def create(user: NewUser): Task[User]
  def getById(id: User.Id): Task[Option[User]]
  def findByEmail(email: String): Task[Option[User]]
