//@when todo
package {{package}}.todo

//@if tapir
import dev.cheleb.ziotapir.server.BaseController
//@end
import {{package}}.domain.todo.Todo
//@if tapir
import sttp.capabilities.zio.ZioStreams
//@else
import sttp.model.StatusCode
//@end
import sttp.tapir.server.ServerEndpoint
//@if tapir
import sttp.tapir.ztapir.*
//@end
import zio.*

//@if tapir
class TodoController private (todoService: TodoService) extends BaseController[ZioStreams]:

  private val list: ServerEndpoint[Any, Task] =
    TodoEndpoint.list.zServerLogic(_ => todoService.list.map(_.map(toView).toList))

  private val create: ServerEndpoint[Any, Task] =
    TodoEndpoint.create.zServerLogic(request => todoService.create(request.title).map(toView))

  private val update: ServerEndpoint[Any, Task] =
    TodoEndpoint.update.zServerLogic((id, request) => todoService.setDone(id, request.done).map(toView))

  override val routes: List[ServerEndpoint[Any, Task]] = List(list, create, update)

  private def toView(todo: Todo): TodoView = TodoView(todo.id, todo.title, todo.done, todo.creationDate)

object TodoController:
  def makeZIO: URIO[TodoService, TodoController] =
    ZIO.serviceWith[TodoService](new TodoController(_))
//@else
object TodoController:

  def routes(todoService: TodoService): List[ServerEndpoint[Any, Task]] = List(
    TodoEndpoint.list.serverLogic[Task](_ => handle(todoService.list.map(_.map(toView).toList))),
    TodoEndpoint.create.serverLogic[Task](request => handle(todoService.create(request.title).map(toView))),
    TodoEndpoint.update.serverLogic[Task]((id, request) => handle(todoService.setDone(id, request.done).map(toView)))
  )

  private def handle[A](effect: Task[A]): UIO[Either[(StatusCode, String), A]] =
    effect.either.map(_.left.map {
      case e: IllegalArgumentException         => (StatusCode.BadRequest, e.getMessage())
      case e: java.util.NoSuchElementException => (StatusCode.NotFound, e.getMessage())
      case e                                   => (StatusCode.InternalServerError, e.getMessage())
    })

  private def toView(todo: Todo): TodoView = TodoView(todo.id, todo.title, todo.done, todo.creationDate)
//@end
