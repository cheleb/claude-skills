//@when magnum
package {{package}}.repository

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import {{package}}.config.DatabaseConfig
import zio.*

import javax.sql.DataSource

/**
 * Pooled DataSource, closed when the server scope ends.
 */
val datasourceLayer: TaskLayer[DataSource] =
  DatabaseConfig.layer >>> ZLayer.scoped {
    for
      config     <- ZIO.service[DatabaseConfig]
      dataSource <- ZIO.fromAutoCloseable(ZIO.attempt {
                      val hikari = HikariConfig()
                      hikari.setJdbcUrl(config.url)
                      hikari.setUsername(config.user)
                      hikari.setPassword(config.password)
                      hikari.setMaximumPoolSize(config.maximumPoolSize)
                      HikariDataSource(hikari)
                    })
    yield dataSource
  }
