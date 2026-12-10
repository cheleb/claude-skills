//@when todo
package {{package}}.domain.todo.ports

import {{package}}.domain.todo.*
import zio.*

trait TodoPersistencePort:
  def create(todo: NewTodo): Task[Todo]
  def findAll(): Task[Vector[Todo]]
  def setDone(id: Todo.Id, done: Boolean): Task[Option[Todo]]
