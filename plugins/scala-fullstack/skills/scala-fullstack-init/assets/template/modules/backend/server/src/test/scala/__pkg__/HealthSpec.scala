//@when !auth
package {{package}}

import {{package}}.http.endpoints.HealthEndpoint
import zio.test.*

object HealthSpec extends ZIOSpecDefault:
  def spec = suite("Health endpoint")(
    test("is exposed under /api/health") {
      assertTrue(HealthEndpoint.health.showPathTemplate() == "/api/health")
    }
  )
