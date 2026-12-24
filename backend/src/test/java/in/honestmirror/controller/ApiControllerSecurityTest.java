package in.honestmirror.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import in.honestmirror.service.HonestMirrorService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ApiController.class,AdminController.class})
@Import({ApiExceptionHandler.class,in.honestmirror.config.SecurityConfig.class})
class ApiControllerSecurityTest {
  @Autowired MockMvc mvc;
  @MockBean HonestMirrorService service;
  @MockBean org.springframework.jdbc.core.JdbcTemplate jdbc;

  @Test void emptyCreatePayloadReturnsBadRequest() throws Exception {
    mvc.perform(post("/api/mirrors").contentType(MediaType.APPLICATION_JSON).content("{}"))
      .andExpect(status().isBadRequest());
  }

  @Test void emptyFeedbackPayloadReturnsBadRequest() throws Exception {
    mvc.perform(post("/api/mirrors/test/responses").contentType(MediaType.APPLICATION_JSON).content("{}"))
      .andExpect(status().isBadRequest());
  }

  @Test void malformedJsonReturnsBadRequest() throws Exception {
    mvc.perform(post("/api/mirrors").contentType(MediaType.APPLICATION_JSON).content("{"))
      .andExpect(status().isBadRequest());
  }

  @Test void missingDashboardClaimReturnsUnauthorized() throws Exception {
    mvc.perform(get("/api/mirrors/test/dashboard"))
      .andExpect(status().isUnauthorized());
  }

  @Test void invalidDashboardClaimReturnsUnauthorized() throws Exception {
    org.mockito.Mockito.when(service.dashboard(org.mockito.ArgumentMatchers.eq("test"),org.mockito.ArgumentMatchers.eq("wrong")))
      .thenThrow(new SecurityException("Invalid claim token"));
    mvc.perform(get("/api/mirrors/test/dashboard").header("X-Mirror-Claim-Token","wrong"))
      .andExpect(status().isUnauthorized());
  }

  @Test void adminRequiresAuthentication() throws Exception {
    mvc.perform(get("/api/admin/monitoring")).andExpect(status().isForbidden());
  }

  @Test void privateDashboardRequiresBearerToken() throws Exception {
    mvc.perform(get("/api/private/dashboard")).andExpect(status().isUnauthorized());
  }

  @Test void privateDashboardUnknownBearerReturnsUnauthorized() throws Exception {
    org.mockito.Mockito.when(service.privateDashboard(org.mockito.ArgumentMatchers.eq("unknown")))
      .thenThrow(new SecurityException("Invalid private link"));
    mvc.perform(get("/api/private/dashboard").header("Authorization","Bearer unknown"))
      .andExpect(status().isUnauthorized());
  }

  @Test void secretCodeAccessInvalidIsGenericUnauthorized() throws Exception {
    org.mockito.Mockito.when(service.privateDashboard(org.mockito.ArgumentMatchers.eq("bad-code")))
      .thenThrow(new SecurityException("Invalid private link"));
    mvc.perform(post("/api/private/dashboard/access").contentType(MediaType.APPLICATION_JSON)
      .content("{\"secretCode\":\"bad-code\"}"))
      .andExpect(status().isUnauthorized())
      .andExpect(jsonPath("$.error").value("Invalid Secret Code. Please try again."));
  }
}
