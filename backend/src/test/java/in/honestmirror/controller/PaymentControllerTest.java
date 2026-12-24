package in.honestmirror.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import in.honestmirror.dto.Dtos.VerifyPaymentRequest;
import in.honestmirror.service.HonestMirrorService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.util.ReflectionTestUtils;

class PaymentControllerTest {
  @Test void rejectsInvalidSignature(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    PaymentController controller=new PaymentController(jdbc,mock(HonestMirrorService.class));
    ReflectionTestUtils.setField(controller,"secret","test-secret");
    var result=controller.verify(new VerifyPaymentRequest("order","payment","bad"));
    assertEquals(400,result.getStatusCode().value());
  }

  @Test void blankPaymentSecretRejectsVerificationWithoutUnlock(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    PaymentController controller=new PaymentController(jdbc,mock(HonestMirrorService.class));
    ReflectionTestUtils.setField(controller,"secret","");
    var result=controller.verify(new VerifyPaymentRequest("order","payment","signature"));
    assertEquals(400,result.getStatusCode().value());
    verifyNoInteractions(jdbc);
  }

  @Test void verifiesSignatureAndGrantsUnlock(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID payment=UUID.randomUUID(), mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select id from payments where razorpay_order_id=?"),eq(UUID.class),eq("order"))).thenReturn(payment);
    when(jdbc.queryForObject(eq("select mirror_id from payments where id=?"),eq(UUID.class),eq(payment))).thenReturn(mirror);
    PaymentController controller=new PaymentController(jdbc,mock(HonestMirrorService.class));
    ReflectionTestUtils.setField(controller,"secret","test-secret");
    String signature=hmac("order|pay_123","test-secret");
    var result=controller.verify(new VerifyPaymentRequest("order","pay_123",signature));
    assertEquals(200,result.getStatusCode().value());
    verify(jdbc).update(eq("insert into unlocks(id,mirror_id,payment_id) values (?,?,?) on conflict(mirror_id) do update set payment_id=excluded.payment_id"),any(),eq(mirror),eq(payment));
  }

  @Test void liveCampaignMissingCredentialsDoesNotCreateOrder(){
    HonestMirrorService service=mock(HonestMirrorService.class);
    when(service.campaign()).thenReturn(new in.honestmirror.dto.Dtos.CampaignStatus("LIVE",true,true,true));
    PaymentController controller=new PaymentController(mock(JdbcTemplate.class),service);
    ReflectionTestUtils.setField(controller,"keyId","");
    ReflectionTestUtils.setField(controller,"secret","");
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select m.id from private_dashboard_access pda join mirrors m on m.id=pda.mirror_id where pda.token_hash=? and m.slug=?"),eq(UUID.class),anyString(),eq("test"))).thenReturn(mirror);
    controller=new PaymentController(jdbc,service);
    ReflectionTestUtils.setField(controller,"keyId","");
    ReflectionTestUtils.setField(controller,"secret","");
    ResponseEntity<?> result=controller.order("test","Bearer secret");
    assertEquals(503,result.getStatusCode().value());
  }

  @Test void scheduledCampaignBlocksOrderWithoutExternalCall(){
    HonestMirrorService service=mock(HonestMirrorService.class);
    when(service.campaign()).thenReturn(new in.honestmirror.dto.Dtos.CampaignStatus("SCHEDULED",false,false,false));
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    UUID mirror=UUID.randomUUID();
    when(jdbc.queryForObject(eq("select m.id from private_dashboard_access pda join mirrors m on m.id=pda.mirror_id where pda.token_hash=? and m.slug=?"),eq(UUID.class),anyString(),eq("test"))).thenReturn(mirror);
    PaymentController controller=new PaymentController(jdbc,service);
    ResponseEntity<?> result=controller.order("test","Bearer secret");
    assertEquals(409,result.getStatusCode().value());
  }

  @Test void webhookUsesDatabaseUpsertForDuplicateEvents(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    PaymentController controller=new PaymentController(jdbc,mock(HonestMirrorService.class));
    ReflectionTestUtils.setField(controller,"webhookSecret","test-webhook-secret");
    byte[] body="{\"event\":\"payment.captured\"}".getBytes(StandardCharsets.UTF_8);
    String key="test-webhook-secret";
    String signature=hmac(new String(body,StandardCharsets.UTF_8),key);
    assertEquals(200,controller.webhook("payment.captured",signature,body).getStatusCode().value());
    assertEquals(200,controller.webhook("payment.captured",signature,body).getStatusCode().value());
    verify(jdbc,times(2)).update(eq("insert into payment_webhook_events(id,provider_event_id,event_type,payload,processed) values (?,?,?,?,true) on conflict(provider_event_id) do update set processed=true"),any(),anyString(),eq("payment.captured"),anyString());
  }

  @Test void rejectsInvalidSecretForOrder(){
    JdbcTemplate jdbc=mock(JdbcTemplate.class);
    when(jdbc.queryForObject(eq("select m.id from private_dashboard_access pda join mirrors m on m.id=pda.mirror_id where pda.token_hash=? and m.slug=?"),eq(UUID.class),anyString(),eq("test"))).thenThrow(new org.springframework.dao.EmptyResultDataAccessException(1));
    PaymentController controller=new PaymentController(jdbc,mock(HonestMirrorService.class));
    ResponseEntity<?> result=controller.order("test","Bearer wrong");
    assertEquals(401,result.getStatusCode().value());
  }

  private static String hmac(String data,String key){
    try{Mac mac=Mac.getInstance("HmacSHA256");mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8),"HmacSHA256"));var bytes=mac.doFinal(data.getBytes(StandardCharsets.UTF_8));var out=new StringBuilder();for(byte b:bytes)out.append(String.format("%02x",b));return out.toString();}catch(Exception e){throw new RuntimeException(e);}
  }
}
