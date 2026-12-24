package in.honestmirror.controller;
import in.honestmirror.dto.Dtos.VerifyPaymentRequest;
import in.honestmirror.service.HonestMirrorService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import org.springframework.dao.EmptyResultDataAccessException;
import java.util.*;
@RestController
public class PaymentController {
 private final JdbcTemplate jdbc; private final HonestMirrorService service; private final RestTemplate restTemplate;
 @Value("${razorpay.key-id}") String keyId; @Value("${razorpay.key-secret}") String secret;
 @Value("${razorpay.webhook-secret:}") String webhookSecret;
 @Value("${public-app-url:http://localhost:3000}") String publicAppUrl;
 public PaymentController(JdbcTemplate jdbc,HonestMirrorService service){this(jdbc,service,new RestTemplate());}
 @Autowired public PaymentController(JdbcTemplate jdbc,HonestMirrorService service,RestTemplate restTemplate){this.jdbc=jdbc;this.service=service;this.restTemplate=restTemplate;}
 @PostMapping("/api/payments/orders")
 public ResponseEntity<?> order(@RequestParam String mirrorSlug,@RequestHeader(value="Authorization",required=false) String authorization){
  if(authorization==null||!authorization.startsWith("Bearer ")) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","Invalid Secret Code. Please try again."));
  String secretCode=authorization.substring(7).trim();
  if(secretCode.isBlank()) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","Invalid Secret Code. Please try again."));
  UUID mirror;
  try{mirror=jdbc.queryForObject("select m.id from private_dashboard_access pda join mirrors m on m.id=pda.mirror_id where pda.token_hash=? and m.slug=?",UUID.class,sha256(secretCode),mirrorSlug);}
  catch(EmptyResultDataAccessException e){return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error","Invalid Secret Code. Please try again."));}
  if(!service.campaign().acceptsPayments()) return ResponseEntity.status(409).body(Map.of("error","Payments closed"));
  if(keyId==null||keyId.isBlank()||secret==null||secret.isBlank()) return ResponseEntity.status(503).body(Map.of("error","Razorpay credentials are not configured"));
  var headers=new HttpHeaders();headers.setBasicAuth(keyId,secret);headers.setContentType(MediaType.APPLICATION_JSON);
  var body=Map.of("amount",9900,"currency","INR","receipt","mirror-"+mirror);
  var response=restTemplate.postForEntity("https://api.razorpay.com/v1/orders",new HttpEntity<>(body,headers),Map.class);
  Map<?,?> order=response.getBody(); UUID payment=UUID.randomUUID();
  jdbc.update("insert into payments(id,mirror_id,razorpay_order_id,amount_minor,currency) values (?,?,?,?,?)",payment,mirror,String.valueOf(order.get("id")),9900,"INR");
  return ResponseEntity.ok(order);
 }
 @PostMapping("/api/payments/verify")
 @Transactional public ResponseEntity<?> verify(@Valid @RequestBody VerifyPaymentRequest r){
  if(secret==null||secret.isBlank()) return ResponseEntity.status(400).body(Map.of("error","Invalid payment signature"));
  if(!hmac(r.razorpayOrderId()+"|"+r.razorpayPaymentId(),secret).equals(r.razorpaySignature())) return ResponseEntity.status(400).body(Map.of("error","Invalid payment signature"));
  UUID payment=jdbc.queryForObject("select id from payments where razorpay_order_id=?",UUID.class,r.razorpayOrderId());
  jdbc.update("update payments set razorpay_payment_id=?,state='PAID' where id=?",r.razorpayPaymentId(),payment);
  UUID mirror=jdbc.queryForObject("select mirror_id from payments where id=?",UUID.class,payment);
  jdbc.update("insert into unlocks(id,mirror_id,payment_id) values (?,?,?) on conflict(mirror_id) do update set payment_id=excluded.payment_id",UUID.randomUUID(),mirror,payment);
  Integer accessCount=jdbc.queryForObject("select count(*) from private_dashboard_access where mirror_id=?",Integer.class,mirror);
  if(accessCount!=null&&accessCount>0) return ResponseEntity.ok(Map.of("unlocked",true,"privateDashboardEstablished",true));
  byte[] tokenBytes=new byte[32];
  new SecureRandom().nextBytes(tokenBytes);
  String token=Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
  jdbc.update("insert into private_dashboard_access(id,mirror_id,token_hash) values (?,?,?)",UUID.randomUUID(),mirror,sha256(token));
  String configuredBase=publicAppUrl==null||publicAppUrl.isBlank()?"http://localhost:3000":publicAppUrl;
  String base=configuredBase.endsWith("/")?configuredBase.substring(0,configuredBase.length()-1):configuredBase;
  return ResponseEntity.ok(Map.of("unlocked",true,"privateDashboardUrl",base+"/private-dashboard#"+token));
 }
 @PostMapping("/webhooks/razorpay")
 public ResponseEntity<Void> webhook(@RequestHeader("X-Razorpay-Event") String event,@RequestHeader("X-Razorpay-Signature") String signature,@RequestBody byte[] body){
  if(webhookSecret==null||webhookSecret.isBlank()||!hmac(new String(body,StandardCharsets.UTF_8),webhookSecret).equals(signature)) return ResponseEntity.status(400).build();
  jdbc.update("insert into payment_webhook_events(id,provider_event_id,event_type,payload,processed) values (?,?,?,?,true) on conflict(provider_event_id) do update set processed=true",UUID.randomUUID(),event+"-"+body.length,event,new String(body,StandardCharsets.UTF_8));
  return ResponseEntity.ok().build();
 }
 private String hmac(String data,String key){try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));var b=mac.doFinal(data.getBytes(StandardCharsets.UTF_8));var s=new StringBuilder();for(byte x:b)s.append(String.format("%02x",x));return s.toString();}catch(Exception e){throw new IllegalStateException(e);}}
 private String sha256(String value){try{var digest=java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));var out=new StringBuilder();for(byte b:digest)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new IllegalStateException(e);}}
}
