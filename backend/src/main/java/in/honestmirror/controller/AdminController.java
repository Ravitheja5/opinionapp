package in.honestmirror.controller;

import java.util.Map;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

  @PostMapping("/test-mirrors")
  @Transactional
  public ResponseEntity<?> testMirrors(){
    if(!"true".equalsIgnoreCase(System.getenv().getOrDefault("ADMIN_TEST_MIRROR_ENABLED","false"))||
       System.getenv().get("ADMIN_API_TOKEN")==null||System.getenv().get("ADMIN_API_TOKEN").isBlank()) return ResponseEntity.notFound().build();
    List<Map<String,String>> created=new ArrayList<>();
    for(int i=1;i<=6;i++){
      UUID creator=UUID.randomUUID(),mirror=UUID.randomUUID();
      byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);
      String secret=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
      String slug="test-mirror-"+UUID.randomUUID().toString().substring(0,8);
      jdbc.update("insert into creators(id,email,display_name) values (?,null,?)",creator,"TEST DATA "+i);
      jdbc.update("insert into mirrors(id,creator_id,slug,display_name,claim_token_hash,status,is_test) values (?,?,?,?,?,?,true)",mirror,creator,slug,"TEST DATA "+i,sha256(secret),"TEST_DATA");
      jdbc.update("insert into private_dashboard_access(id,mirror_id,token_hash) values (?,?,?)",UUID.randomUUID(),mirror,sha256(secret));
      String[] defaultCodes={"real-best","real-habit","real-respect","deep-memory","deep-different","deep-never-change","funny-predictable","funny-famous","optional-anything"};
      for(int position=0;position<defaultCodes.length;position++){
        UUID question=jdbc.queryForObject("select id from questions where code=?",UUID.class,defaultCodes[position]);
        jdbc.update("insert into mirror_questions(mirror_id,question_id,sort_order) values (?,?,?)",mirror,question,position);
      }
      created.add(Map.of("name","TEST DATA "+i,"slug",slug,"secretCode",secret));
    }
    return ResponseEntity.status(HttpStatus.CREATED).body(created);
  }

  private String sha256(String value){try{var digest=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));var out=new StringBuilder();for(byte b:digest)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
}
