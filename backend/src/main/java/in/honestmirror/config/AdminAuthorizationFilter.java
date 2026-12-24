package in.honestmirror.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class AdminAuthorizationFilter extends OncePerRequestFilter {
  @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
    if(!request.getRequestURI().startsWith("/api/admin/")){chain.doFilter(request,response);return;}
    String configured=System.getenv().get("ADMIN_API_TOKEN");
    if(configured==null||configured.isBlank()){response.sendError(HttpServletResponse.SC_FORBIDDEN);return;}
    String supplied=request.getHeader("Authorization");
    if(supplied!=null&&supplied.startsWith("Bearer "))supplied=supplied.substring(7).trim();
    else supplied=request.getHeader("X-Admin-Token");
    if(supplied==null||!MessageDigest.isEqual(configured.getBytes(StandardCharsets.UTF_8),supplied.getBytes(StandardCharsets.UTF_8))){
      response.sendError(HttpServletResponse.SC_UNAUTHORIZED);return;
    }
    if(request.getRequestURI().equals("/api/admin/test-mirrors")&&!"true".equalsIgnoreCase(System.getenv().getOrDefault("ADMIN_TEST_MIRROR_ENABLED","false"))){
      response.sendError(HttpServletResponse.SC_NOT_FOUND);return;
    }
    SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("admin","",List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))));
    chain.doFilter(request,response);
  }
}
