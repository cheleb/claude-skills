//@when todo
package {{package}}.todo

import {{package}}.domain.todo.*
import {{package}}.domain.todo.ports.TodoPersistencePort
//@if tapir
import {{package}}.domain.errors.NotFoundException
//@end
import zio.*

import java.time.OffsetDateTime
import java.util.UUID

trait TodoService:
  def list: Task[Vector[Todo]]
  def create(title: String): Task[Todo]
  def setDone(id: UUID, done: Boolean): Task[Todo]

class TodoServiceLive private (repository: TodoPersistencePort) extends TodoService:

  override def list: Task[Vector[Todo]] = repository.findAll()

  override def create(title: String): Task[Todo] =
    if title.isBlank then ZIO.fail(IllegalArgumentException("Title must not be empty"))
    else repository.create(NewTodo(title.trim, done = false, OffsetDateTime.now()))

  override def setDone(id: UUID, done: Boolean): Task[Todo] =
//@if tapir
    repository.setDone(Todo.Id(id), done).someOrFail(NotFoundException(s"Todo $id not found"))
//@else
    repository.setDone(Todo.Id(id), done).someOrFail(java.util.NoSuchElementException(s"Todo $id not found"))
//@end

object TodoServiceLive:
  val layer: URLayer[TodoPersistencePort, TodoService] = ZLayer.derive[TodoServiceLive]
