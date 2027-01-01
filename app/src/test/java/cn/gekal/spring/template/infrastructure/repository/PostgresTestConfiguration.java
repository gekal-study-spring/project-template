package cn.gekal.spring.template.infrastructure.repository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** 実際のPostgreSQLを使うテストの設定です。本番と同じバージョン・スキーマで検証します。 */
@TestConfiguration(proxyBeanMethods = false)
class PostgresTestConfiguration {

  // Gradle・IDEともに、テストの作業ディレクトリは app モジュール
  private static final Path DATABASE_DOCKERFILE = Path.of("../database/Dockerfile");
  private static final Path MIGRATION_SCHEMA =
      Path.of("../migration/src/main/resources/db/migration/schema");

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgresContainer() throws IOException {
    return new PostgreSQLContainer(databaseImage());
  }

  /** データ（data/）は環境ごとに異なるため、スキーマだけを適用します。 */
  @Bean(initMethod = "migrate")
  Flyway flyway(DataSource dataSource) {
    return Flyway.configure()
        .dataSource(dataSource)
        .locations("filesystem:" + MIGRATION_SCHEMA)
        // パスの誤りで空のDBに対してテストしないようにする
        .failOnMissingLocations(true)
        .load();
  }

  /** Dependabotの更新にテストも追従させるため、イメージ名は Dockerfile から取得します。 */
  private static String databaseImage() throws IOException {
    return Files.readAllLines(DATABASE_DOCKERFILE).stream()
        .filter(line -> line.startsWith("FROM "))
        .map(line -> line.substring("FROM ".length()).trim())
        .findFirst()
        .orElseThrow();
  }
}
