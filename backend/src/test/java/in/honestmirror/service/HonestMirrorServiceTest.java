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

  @Test void privateDashboardAcceptsMatchingStoredTokenHash(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select mirror_id from private_dashboard_access where token_hash=?"),eq(UUID.class),eq(sha256("private-token")))).thenReturn(mirror);
    when(jdbc.queryForObject(eq("select count(*) from unlocks where mirror_id=?"),eq(Integer.class),eq(mirror))).thenReturn(1);
    when(jdbc.query(eq("select ra.answer_text from responses r join response_answers ra on ra.response_id=r.id where r.mirror_id=? and ra.answer_text is not null order by r.submitted_at limit ?"),any(org.springframework.jdbc.core.RowMapper.class),eq(mirror),eq(100))).thenReturn(java.util.List.of("Kind"));
    when(jdbc.queryForObject(eq("select slug from mirrors where id=?"),eq(String.class),eq(mirror))).thenReturn("test-mirror");
    when(jdbc.queryForObject(eq("select count(*) from responses where mirror_id=?"),eq(Long.class),eq(mirror))).thenReturn(1L);
    var service=serviceAt("2026-12-24T00:00:00Z",jdbc);
    var result=service.privateDashboard("private-token");
    assertTrue(result.unlocked());
    assertEquals(java.util.List.of("Kind"),result.answers());
  }

  @Test void privateDashboardRejectsUnknownToken(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    when(jdbc.queryForObject(eq("select mirror_id from private_dashboard_access where token_hash=?"),eq(UUID.class),anyString())).thenThrow(new org.springframework.dao.EmptyResultDataAccessException(1));
    var service=serviceAt("2026-12-24T00:00:00Z",jdbc);
    assertThrows(SecurityException.class,()->service.privateDashboard("unknown"));
  }

  @Test void testMirrorPrivateDashboardIsUnlockedWithoutPayment(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select mirror_id from private_dashboard_access where token_hash=?"),eq(UUID.class),eq(sha256("test-token")))).thenReturn(mirror);
    when(jdbc.queryForObject(eq("select is_test from mirrors where id=?"),eq(Boolean.class),eq(mirror))).thenReturn(true);
    when(jdbc.queryForObject(eq("select count(*) from unlocks where mirror_id=?"),eq(Integer.class),eq(mirror))).thenReturn(0);
    when(jdbc.query(eq("select ra.answer_text from responses r join response_answers ra on ra.response_id=r.id where r.mirror_id=? and ra.answer_text is not null order by r.submitted_at limit ?"),any(org.springframework.jdbc.core.RowMapper.class),eq(mirror),eq(100))).thenReturn(java.util.List.of("Test answer"));
    when(jdbc.queryForObject(eq("select slug from mirrors where id=?"),eq(String.class),eq(mirror))).thenReturn("test-mirror");
    when(jdbc.queryForObject(eq("select count(*) from responses where mirror_id=?"),eq(Long.class),eq(mirror))).thenReturn(1L);
    var result=serviceAt("2026-12-24T00:00:00Z",jdbc).privateDashboard("test-token");
    assertTrue(result.unlocked());
  }

  @Test void productionMirrorPrivateDashboardRemainsLockedWithoutPayment(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select mirror_id from private_dashboard_access where token_hash=?"),eq(UUID.class),eq(sha256("production-token")))).thenReturn(mirror);
    when(jdbc.queryForObject(eq("select is_test from mirrors where id=?"),eq(Boolean.class),eq(mirror))).thenReturn(false);
    when(jdbc.queryForObject(eq("select count(*) from unlocks where mirror_id=?"),eq(Integer.class),eq(mirror))).thenReturn(0);
    when(jdbc.query(eq("select ra.answer_text from responses r join response_answers ra on ra.response_id=r.id where r.mirror_id=? and ra.answer_text is not null order by r.submitted_at limit ?"),any(org.springframework.jdbc.core.RowMapper.class),eq(mirror),eq(1))).thenReturn(java.util.List.of("Free answer"));
    when(jdbc.queryForObject(eq("select slug from mirrors where id=?"),eq(String.class),eq(mirror))).thenReturn("production-mirror");
    when(jdbc.queryForObject(eq("select count(*) from responses where mirror_id=?"),eq(Long.class),eq(mirror))).thenReturn(3L);
    var result=serviceAt("2026-12-24T00:00:00Z",jdbc).privateDashboard("production-token");
    assertFalse(result.unlocked());
  }

  private static String sha256(String value){
    try{var digest=java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8));var out=new StringBuilder();for(byte b:digest)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new RuntimeException(e);}
  }
}
