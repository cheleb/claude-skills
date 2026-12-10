//@when todo
package {{package}}.domain.todo

import java.time.OffsetDateTime
import java.util.UUID

final case class Todo(id: Todo.Id, title: String, done: Boolean, creationDate: OffsetDateTime)

object Todo:
  opaque type Id <: UUID = UUID
  object Id:
    def apply(uuid: UUID): Id = uuid

final case class NewTodo(title: String, done: Boolean, creationDate: OffsetDateTime)
