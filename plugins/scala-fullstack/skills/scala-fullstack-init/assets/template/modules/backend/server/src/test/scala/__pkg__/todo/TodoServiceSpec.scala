//@when todo
package {{package}}.todo

import {{package}}.domain.todo.*
import {{package}}.domain.todo.ports.TodoPersistencePort
import zio.*
import zio.test.*

import java.util.UUID

object TodoServiceSpec extends ZIOSpecDefault:

  private class InMemoryTodos(ref: Ref[Map[Todo.Id, Todo]]) extends TodoPersistencePort:
    def create(todo: NewTodo): Task[Todo] =
      val created = Todo(Todo.Id(UUID.randomUUID()), todo.title, todo.done, todo.creationDate)
      ref.update(_ + (created.id -> created)).as(created)
    def findAll(): Task[Vector[Todo]]                           = ref.get.map(_.values.toVector)
    def setDone(id: Todo.Id, done: Boolean): Task[Option[Todo]] =
      ref.modify { todos =>
        val updated = todos.get(id).map(_.copy(done = done))
        (updated, updated.fold(todos)(t => todos + (id -> t)))
      }

  private val testLayer: ULayer[TodoService] =
    ZLayer(Ref.make(Map.empty[Todo.Id, Todo]).map(InMemoryTodos(_))) >>> TodoServiceLive.layer

  def spec = suite("TodoService")(
    test("creates and lists todos") {
      for
        service <- ZIO.service[TodoService]
        _       <- service.create("  Write tests ")
        todos   <- service.list
      yield assertTrue(todos.map(_.title) == Vector("Write tests"), todos.forall(!_.done))
    },
    test("rejects an empty title") {
      for
        service <- ZIO.service[TodoService]
        result  <- service.create("   ").exit
      yield assertTrue(result.isFailure)
    },
    test("marks a todo as done") {
      for
        service <- ZIO.service[TodoService]
        todo    <- service.create("Ship it")
        done    <- service.setDone(todo.id, done = true)
      yield assertTrue(done.done)
    }
  ).provideLayer(testLayer)
