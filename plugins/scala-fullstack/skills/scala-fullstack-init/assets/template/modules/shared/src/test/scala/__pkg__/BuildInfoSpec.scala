//@when !auth
package {{package}}

import munit.FunSuite

class BuildInfoSpec extends FunSuite:
  test("build info is generated"):
    assert(BuildInfo.name.nonEmpty)
