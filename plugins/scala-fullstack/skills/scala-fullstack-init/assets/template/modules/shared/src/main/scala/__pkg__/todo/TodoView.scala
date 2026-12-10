//@when todo
package {{package}}.todo

import sttp.tapir.Schema
import zio.json.JsonCodec

import java.time.OffsetDateTime
import java.util.UUID

final case class TodoView(id: UUID, title: String, done: Boolean, creationDate: OffsetDateTime)
    derives JsonCodec,
      Schema

final case class CreateTodo(title: String) derives JsonCodec, Schema

final case class UpdateTodo(done: Boolean) derives JsonCodec, Schema
