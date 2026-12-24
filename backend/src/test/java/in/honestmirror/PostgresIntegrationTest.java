package in.honestmirror;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers(disabledWithoutDocker=true)
class PostgresIntegrationTest {
  @Container
  static PostgreSQLContainer<?> postgres=new PostgreSQLContainer<>("postgres:16-alpine");

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry){
    registry.add("spring.datasource.url",postgres::getJdbcUrl);
    registry.add("spring.datasource.username",postgres::getUsername);
    registry.add("spring.datasource.password",postgres::getPassword);
  }

  @Autowired JdbcTemplate jdbc;

  @Test void flywaySchemaLoadsOnPostgres(){
    assertTrue(jdbc.queryForObject("select count(*) > 0 from information_schema.tables where table_schema='public'",Boolean.class));
    assertEquals(2,jdbc.queryForObject("select count(*) from questions",Integer.class));
  }
}
