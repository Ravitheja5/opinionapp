package in.honestmirror.service;
import in.honestmirror.dto.Dtos.*;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;

@Service
public class HonestMirrorService {
 private final JdbcTemplate jdbc; private final Clock clock; private final SecureRandom random=new SecureRandom();
 @Value("${campaign.payments-enabled:false}") private boolean paymentsEnabled;
 @Value("${razorpay.key-id:}") private String razorpayKeyId;
 @Value("${razorpay.key-secret:}") private String razorpayKeySecret;
 @Value("${razorpay.webhook-secret:}") private String razorpayWebhookSecret;
 public HonestMirrorService(JdbcTemplate jdbc, Clock clock){this.jdbc=jdbc;this.clock=clock;}
 private String random(int bytes){byte[] b=new byte[bytes];random.nextBytes(b);return Base64.getUrlEncoder().withoutPadding().encodeToString(b);}
 private String sha256(String s){try{var d=MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));var out=new StringBuilder();for(byte b:d)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 public CampaignStatus campaign(){
  ZonedDateTime now=ZonedDateTime.now(clock).withZoneSameInstant(ZoneId.of("Asia/Kolkata"));
  try{
   OffsetDateTime storedStart=jdbc.queryForObject("select starts_at from campaign_settings order by starts_at desc limit 1",OffsetDateTime.class);
   OffsetDateTime storedEnd=jdbc.queryForObject("select ends_at from campaign_settings order by starts_at desc limit 1",OffsetDateTime.class);
   if(storedStart!=null&&storedEnd!=null)return campaignAt(now,storedStart.atZoneSameInstant(ZoneId.of("Asia/Kolkata")),storedEnd.atZoneSameInstant(ZoneId.of("Asia/Kolkata")));
  }catch(DataAccessException | IllegalArgumentException ignored){}
  return campaignAt(now);
 }
 public CampaignStatus campaignAt(ZonedDateTime now){
  return campaignAt(now,ZonedDateTime.of(2026,12,24,0,0,0,0,ZoneId.of("Asia/Kolkata")),ZonedDateTime.of(2027,1,3,0,0,0,0,ZoneId.of("Asia/Kolkata")));
 }
 private CampaignStatus campaignAt(ZonedDateTime now,ZonedDateTime start,ZonedDateTime end){
  now=now.withZoneSameInstant(ZoneId.of("Asia/Kolkata"));
  boolean live=!now.isBefore(start)&&now.isBefore(end);
  String state=!now.isBefore(start)?(live?"LIVE":"CLOSED"):"SCHEDULED";
  boolean paymentsLive=live&&paymentsEnabled&&razorpayKeyId!=null&&!razorpayKeyId.isBlank()&&razorpayKeySecret!=null&&!razorpayKeySecret.isBlank()&&razorpayWebhookSecret!=null&&!razorpayWebhookSecret.isBlank();
  return new CampaignStatus(state,live,live,paymentsLive);
 }
 @Transactional public MirrorCreated create(CreateMirrorRequest r){
  List<String> requested=r.questionCodes();
  if(requested!=null&&!requested.isEmpty()&&(requested.size()>8||new HashSet<>(requested).size()!=requested.size())) throw new IllegalArgumentException("Select between 1 and 8 unique questions");
  if(!campaign().acceptsMirrors()) throw new IllegalStateException("Campaign is not accepting mirrors");
  UUID creator=UUID.randomUUID(),mirror=UUID.randomUUID(); String slug=r.displayName().toLowerCase().replaceAll("[^a-z0-9]+","-").replaceAll("^-|-$","")+"-"+random(5).toLowerCase(); String claim=random(24);
  jdbc.update("insert into creators(id,email,display_name) values (?,null,?)",creator,r.displayName());
  jdbc.update("insert into mirrors(id,creator_id,slug,display_name,claim_token_hash) values (?,?,?,?,?)",mirror,creator,slug,r.displayName(),sha256(claim));
   List<String> codes=r.questionCodes();
   if(codes==null||codes.isEmpty()) codes=List.of("real-best","real-habit","real-respect","deep-memory","deep-different","deep-never-change","funny-predictable","funny-famous");
   int index=0;
   for(String code:codes){
    UUID question=jdbc.queryForObject("select id from questions where code=?",UUID.class,code);
    jdbc.update("insert into mirror_questions(mirror_id,question_id,sort_order) values (?,?,?)",mirror,question,index++);
   }
   UUID optional=jdbc.queryForObject("select id from questions where code=?",UUID.class,"optional-anything");
   jdbc.update("insert into mirror_questions(mirror_id,question_id,sort_order) values (?,?,?)",mirror,optional,index);
  jdbc.update("insert into private_dashboard_access(id,mirror_id,token_hash) values (?,?,?)",UUID.randomUUID(),mirror,sha256(claim));
  return new MirrorCreated(mirror,slug,claim,claim);
 }
 public Map<String,Object> getMirror(String slug){
   Map<String,Object> mirror=jdbc.queryForMap("select id,slug,display_name,status from mirrors where slug=?",slug);
   List<Map<String,Object>> questions=jdbc.query("select q.code,q.prompt,mq.sort_order from mirror_questions mq join questions q on q.id=mq.question_id where mq.mirror_id=? and q.code<> 'optional-anything' order by mq.sort_order",(rs,n)->Map.of("code",rs.getString("code"),"prompt",rs.getString("prompt"),"sortOrder",rs.getInt("sort_order")),mirror.get("id"));
   mirror.put("questions",questions);
   return mirror;
 }
 @Transactional public void submit(String slug,SubmitResponseRequest r){
  if(!campaign().acceptsResponses()) throw new IllegalStateException("Campaign is not accepting responses");
  UUID mirror=jdbc.queryForObject("select id from mirrors where slug=?",UUID.class,slug);
  String fp=r.fingerprint()!=null&&r.fingerprint().length()>0?sha256(r.fingerprint()):sha256("anonymous-"+UUID.randomUUID());
  UUID response=UUID.randomUUID();
  try{jdbc.update("insert into responses(id,mirror_id,respondent_name,fingerprint_hash) values (?,?,?,?)",response,mirror,r.respondentName(),fp);}
  catch(DuplicateKeyException e){throw new IllegalArgumentException("Duplicate response");}
  for(var answer:r.answers()){
   UUID question=jdbc.queryForObject("select q.id from questions q join mirror_questions mq on mq.question_id=q.id where mq.mirror_id=? and q.code=?",UUID.class,mirror,answer.questionCode());
   jdbc.update("insert into response_answers(id,response_id,question_id,answer_text) values (?,?,?,?)",UUID.randomUUID(),response,question,answer.answerText());
  }
 }

 public DashboardResponse dashboard(String slug,String claimToken){
  UUID mirror=jdbc.queryForObject("select id from mirrors where slug=?",UUID.class,slug);
  String stored=jdbc.queryForObject("select claim_token_hash from mirrors where id=?",String.class,mirror);
  if(claimToken==null||!sha256(claimToken).equals(stored)) throw new SecurityException("Invalid claim token");
  long total=jdbc.queryForObject("select count(*) from responses where mirror_id=?",Long.class,mirror);
  Boolean isTest=jdbc.queryForObject("select is_test from mirrors where id=?",Boolean.class,mirror);
  Integer unlockedCount=jdbc.queryForObject("select count(*) from unlocks where mirror_id=?",Integer.class,mirror);
  boolean unlocked=(isTest!=null&&isTest)||unlockedCount!=null&&unlockedCount>0;
  List<ResponseView> cards=responseCards(mirror);
  List<ResponseView> visible=unlocked?cards:cards.stream().limit(1).toList();
  List<String> free=visible.stream().flatMap(card->card.answers().stream()).map(QuestionAnswerView::answer).toList();
  return new DashboardResponse(total,unlocked?total: (total>1?1:total),free,visible);
 }

 public PrivateDashboardResponse privateDashboard(String token){
  if(token==null||token.isBlank()) throw new SecurityException("Private link required");
  UUID mirror;
  try{mirror=jdbc.queryForObject("select mirror_id from private_dashboard_access where token_hash=?",UUID.class,sha256(token));}
  catch(org.springframework.dao.EmptyResultDataAccessException e){throw new SecurityException("Invalid private link");}
   Boolean isTest=jdbc.queryForObject("select is_test from mirrors where id=?",Boolean.class,mirror);
   Integer unlockedCount=jdbc.queryForObject("select count(*) from unlocks where mirror_id=?",Integer.class,mirror);
   boolean unlocked=(isTest!=null&&isTest)||unlockedCount!=null&&unlockedCount>0;
   List<ResponseView> cards=responseCards(mirror);
   List<ResponseView> visible=unlocked?cards:cards.stream().limit(1).toList();
   List<String> answers=visible.stream().flatMap(card->card.answers().stream()).map(QuestionAnswerView::answer).toList();
  String slug=jdbc.queryForObject("select slug from mirrors where id=?",String.class,mirror);
   long responseCount=jdbc.queryForObject("select count(*) from responses where mirror_id=?",Long.class,mirror);
   return new PrivateDashboardResponse(unlocked,slug,responseCount,answers,isTest!=null&&isTest,visible);
 }

 private List<ResponseView> responseCards(UUID mirror){
  String sql="select r.id response_id,ra.question_id,q.prompt,ra.answer_text,mq.sort_order from responses r join response_answers ra on ra.response_id=r.id join questions q on q.id=ra.question_id join mirror_questions mq on mq.mirror_id=r.mirror_id and mq.question_id=ra.question_id where r.mirror_id=? and ra.answer_text is not null order by r.submitted_at asc,mq.sort_order asc";
  List<ResponseRow> rows=jdbc.query(sql,(rs,n)->new ResponseRow(UUID.fromString(rs.getString("response_id")),UUID.fromString(rs.getString("question_id")),rs.getString("prompt"),rs.getString("answer_text")),mirror);
  java.util.LinkedHashMap<UUID,List<QuestionAnswerView>> grouped=new java.util.LinkedHashMap<>();
  for(ResponseRow row:rows) grouped.computeIfAbsent(row.responseId(),k->new java.util.ArrayList<>()).add(new QuestionAnswerView(row.questionId(),row.question(),row.answer()));
  return grouped.entrySet().stream().map(entry->new ResponseView(entry.getKey(),List.copyOf(entry.getValue()))).toList();
 }

 private record ResponseRow(UUID responseId,UUID questionId,String question,String answer){}

 @Transactional public void report(AbuseReportRequest r){
  UUID mirror=null;
  try{mirror=jdbc.queryForObject("select id from mirrors where slug=?",UUID.class,r.mirrorSlug());}catch(org.springframework.dao.EmptyResultDataAccessException ignored){}
  jdbc.update("insert into abuse_reports(id,mirror_id,reason) values (?,?,?)",UUID.randomUUID(),mirror,r.reason());
 }
}
