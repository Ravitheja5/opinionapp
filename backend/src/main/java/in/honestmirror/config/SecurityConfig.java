package in.honestmirror.config;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.*;
import java.util.List;
@Configuration
public class SecurityConfig {
 @Bean SecurityFilterChain filter(HttpSecurity http) throws Exception {
  http.csrf(csrf->{csrf.ignoringRequestMatchers("/api/**","/webhooks/**");})
   .cors(c->c.configurationSource(cors()))
   .authorizeHttpRequests(a->a.requestMatchers("/api/admin/**").authenticated().requestMatchers("/actuator/health","/api/**","/webhooks/**").permitAll().anyRequest().authenticated());
  return http.build();
 }
 @Bean CorsConfigurationSource cors(){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(List.of(System.getenv().getOrDefault("APP_FRONTEND_ORIGIN","http://localhost:3000")));c.setAllowedMethods(List.of("GET","POST","OPTIONS"));c.setAllowedHeaders(List.of("*"));c.setAllowCredentials(true);var s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;}
}
