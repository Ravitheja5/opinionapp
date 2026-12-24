package in.honestmirror.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import in.honestmirror.service.HonestMirrorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PaymentController.class)
@Import({ApiExceptionHandler.class,in.honestmirror.config.SecurityConfig.class,in.honestmirror.config.HttpConfig.class})
class PaymentControllerSecurityTest {
  @Autowired MockMvc mvc;
  @Autowired PaymentController controller;
  @MockBean HonestMirrorService service;
  @MockBean org.springframework.jdbc.core.JdbcTemplate jdbc;

  @Test void invalidPaymentSignatureReturnsBadRequest() throws Exception {
    ReflectionTestUtils.setField(controller,"secret","test-secret");
    mvc.perform(post("/api/payments/verify").contentType(MediaType.APPLICATION_JSON).content(
      "{\"razorpayOrderId\":\"order\",\"razorpayPaymentId\":\"payment\",\"razorpaySignature\":\"bad\"}"))
      .andExpect(status().isBadRequest());
  }
}
