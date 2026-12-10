//@when todo
package {{package}}.backend.magnum

import com.augustnagro.magnum.*
import com.augustnagro.magnum.ziomagnum.*
import {{package}}.domain.todo.*
import {{package}}.domain.todo.ports.TodoPersistencePort
import io.scalaland.chimney.dsl.*
import zio.*

import java.time.OffsetDateTime
import javax.sql.DataSource

@Table(PostgresDbType, SqlNameMapper.CamelToSnakeCase)
@SqlName("todos")
final case class NewTodoEntity(
  title: String,
  done: Boolean,
  creationDate: OffsetDateTime
) derives DbCodec

@Table(PostgresDbType, SqlNameMapper.CamelToSnakeCase)
@SqlName("todos")
final case class TodoEntity(
  @Id id: Todo.Id,
  title: String,
  done: Boolean,
  creationDate: OffsetDateTime
) derives DbCodec

object TodoEntity extends UUIDMapper[Todo.Id](identity, Todo.Id.apply)

class TodoMagnumPersistenceAdapterLive private (using DataSource, SqlLogger) extends TodoPersistencePort:

  import TodoEntity.given

  private val repo = Repo[NewTodoEntity, TodoEntity, Todo.Id]

  override def create(todo: NewTodo): Task[Todo] =
    repo.zInsertReturning(todo.transformInto[NewTodoEntity]).map(_.transformInto[Todo])

  override def findAll(): Task[Vector[Todo]] =
    sql"SELECT id, title, done, creation_date FROM todos ORDER BY creation_date"
      .zQuery[TodoEntity]
      .map(_.map(_.transformInto[Todo]))

  override def setDone(id: Todo.Id, done: Boolean): Task[Option[Todo]] =
    for
      _    <- sql"UPDATE todos SET done = $done WHERE id = $id".zUpdate
      todo <- repo.zFindById(id)
    yield todo.map(_.transformInto[Todo])

object TodoMagnumPersistenceAdapterLive:
  val layer: URLayer[DataSource & SqlLogger, TodoPersistencePort] =
    ZLayer.derive[TodoMagnumPersistenceAdapterLive]
