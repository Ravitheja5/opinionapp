package in.honestmirror.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import in.honestmirror.dto.Dtos.*;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

class HonestMirrorServiceTest {
  private HonestMirrorService serviceAt(String iso, JdbcTemplate jdbc) {
    Clock clock=Clock.fixed(Instant.parse(iso),ZoneOffset.UTC);
    return new HonestMirrorService(jdbc,clock);
  }

  @Test void scheduledBeforeCampaignStart(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    var status=serviceAt("2026-12-23T18:29:59Z",jdbc).campaignAt(ZonedDateTime.parse("2026-12-23T23:59:59+05:30"));
    assertEquals("SCHEDULED",status.state());
    assertFalse(status.acceptsMirrors());
  }

  @Test void liveAtCampaignStart(){
    var status=serviceAt("2026-12-23T18:30:00Z",mock(JdbcTemplate.class)).campaign();
    assertEquals("LIVE",status.state());
    assertTrue(status.acceptsResponses());
  }

  @Test void closedAtExclusiveEnd(){
    var status=serviceAt("2027-01-02T18:30:00Z",mock(JdbcTemplate.class)).campaign();
    assertEquals("CLOSED",status.state());
    assertFalse(status.acceptsPayments());
  }

  @Test void dashboardRejectsInvalidClaim(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select id from mirrors where slug=?"),eq(UUID.class),eq("test"))).thenReturn(mirror);
    when(jdbc.queryForObject(eq("select claim_token_hash from mirrors where id=?"),eq(String.class),eq(mirror))).thenReturn("not-the-token");
    var service=serviceAt("2026-12-31T00:00:00Z",jdbc);
    assertThrows(SecurityException.class,()->service.dashboard("test","wrong"));
  }

  @Test void submitStoresAnswers() {
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID(), question=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select id from mirrors where slug=?"),eq(UUID.class),eq("test"))).thenReturn(mirror);
    when(jdbc.queryForObject(eq("select id from questions where code=?"),eq(UUID.class),eq("overall"))).thenReturn(question);
    var service=serviceAt("2026-12-31T00:00:00Z",jdbc);
    service.submit("test",new SubmitResponseRequest("Alex",java.util.List.of(new Answer("overall","Kind")), "fingerprint"));
    verify(jdbc,times(2)).update(anyString(), any(Object[].class));
  }

  @Test void createRejectsMoreThanEightUniqueQuestionsBeforeDatabaseWrites(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    var service=serviceAt("2026-12-31T00:00:00Z",jdbc);
    var codes=java.util.stream.IntStream.range(0,9).mapToObj(i->"question-"+i).toList();
    assertThrows(IllegalArgumentException.class,()->service.create(new CreateMirrorRequest("Test",codes)));
    verifyNoInteractions(jdbc);
  }

  @Test void createRejectsDuplicateQuestionsBeforeDatabaseWrites(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    var service=serviceAt("2026-12-31T00:00:00Z",jdbc);
    assertThrows(IllegalArgumentException.class,()->service.create(new CreateMirrorRequest("Test",java.util.List.of("one","one"))));
    verifyNoInteractions(jdbc);
  }
}
