package in.honestmirror.config;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.web.cors.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
@Configuration
public class SecurityConfig {
 @Bean SecurityFilterChain filter(HttpSecurity http) throws Exception {
  http.csrf(csrf->{csrf.ignoringRequestMatchers("/api/**","/webhooks/**");})
   .cors(c->c.configurationSource(cors()))
   .addFilterBefore(new AdminAuthorizationFilter(),AuthorizationFilter.class)
   .authorizeHttpRequests(a->a.requestMatchers("/api/admin/**").authenticated().requestMatchers("/actuator/health","/api/**","/webhooks/**").permitAll().anyRequest().authenticated());
  return http.build();
 }
 @Bean CorsConfigurationSource cors(){
  CorsConfiguration c=new CorsConfiguration();
  List<String> origins=new ArrayList<>();
  String configuredOrigins=System.getenv().getOrDefault("APP_FRONTEND_ORIGIN","http://localhost:3000");
  Arrays.stream(configuredOrigins.split(",")).map(String::trim).filter(s->!s.isBlank()).forEach(origins::add);
  origins.add("https://honestmirror.in");
  origins.add("https://www.honestmirror.in");
  c.setAllowedOrigins(origins.stream().distinct().toList());
  c.setAllowedOriginPatterns(Arrays.stream(System.getenv().getOrDefault("APP_FRONTEND_ORIGIN_PATTERNS","https://*.vercel.app").split(",")).map(String::trim).filter(s->!s.isBlank()).toList());
  c.setAllowedMethods(List.of("GET","POST","OPTIONS"));
  c.setAllowedHeaders(List.of("*"));
  c.setAllowCredentials(true);
  var s=new UrlBasedCorsConfigurationSource();
  s.registerCorsConfiguration("/**",c);
  return s;
 }
}
