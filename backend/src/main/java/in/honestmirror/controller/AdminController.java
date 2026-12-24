package in.honestmirror.controller;

import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
  private final JdbcTemplate jdbc;
  public AdminController(JdbcTemplate jdbc){this.jdbc=jdbc;}

  @GetMapping("/monitoring")
  public Map<String,Object> monitoring(){
    return Map.of(
      "mirrors", jdbc.queryForObject("select count(*) from mirrors",Long.class),
      "responses", jdbc.queryForObject("select count(*) from responses",Long.class),
      "openReports", jdbc.queryForObject("select count(*) from abuse_reports where status='OPEN'",Long.class)
    );
  }
}
