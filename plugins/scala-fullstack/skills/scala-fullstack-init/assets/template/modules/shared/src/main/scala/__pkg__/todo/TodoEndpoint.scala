//@when todo
package {{package}}.todo

//@if tapir
import {{package}}.BaseEndpoint
//@end
import sttp.tapir.*
import sttp.tapir.json.zio.*

import java.util.UUID

//@if tapir
object TodoEndpoint extends BaseEndpoint:

  private val todos = baseEndpoint.tag("todo").in("todos")
//@else
object TodoEndpoint:

  private val todos = endpoint.tag("todo").in("api" / "todos").errorOut(statusCode.and(stringBody))
//@end

  val list = todos
    .name("listTodos")
    .get
    .out(jsonBody[List[TodoView]])
    .description("List all todos")

  val create = todos
    .name("createTodo")
    .post
    .in(jsonBody[CreateTodo].example(CreateTodo("Write the first feature")))
    .out(jsonBody[TodoView])
    .description("Create a todo")

  val update = todos
    .name("updateTodo")
    .put
    .in(path[UUID]("id"))
    .in(jsonBody[UpdateTodo])
    .out(jsonBody[TodoView])
    .description("Mark a todo as done / not done")
