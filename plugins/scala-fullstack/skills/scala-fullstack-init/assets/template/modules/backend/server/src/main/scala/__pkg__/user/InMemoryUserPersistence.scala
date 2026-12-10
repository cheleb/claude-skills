//@when auth && !magnum
package {{package}}.user

import {{package}}.domain.user.*
import {{package}}.domain.user.ports.UserPersistencePort
import zio.*

import java.util.UUID

/**
 * Non-persistent user store: users are lost on restart. Replace with a
 * database adapter implementing [[UserPersistencePort]].
 */
class InMemoryUserPersistence private (users: Ref[Map[User.Id, User]]) extends UserPersistencePort:

  override def create(user: NewUser): Task[User] =
    for
      id     <- ZIO.succeed(User.Id(UUID.randomUUID()))
      created = User(id, user.firstname, user.lastname, user.email, user.hashedPassword, user.creationDate)
      _      <- users.update(_ + (id -> created))
    yield created

  override def getById(id: User.Id): Task[Option[User]] = users.get.map(_.get(id))

  override def findByEmail(email: String): Task[Option[User]] = users.get.map(_.values.find(_.email == email))

object InMemoryUserPersistence:
  val layer: ULayer[UserPersistencePort] =
    ZLayer(Ref.make(Map.empty[User.Id, User]).map(InMemoryUserPersistence(_)))
