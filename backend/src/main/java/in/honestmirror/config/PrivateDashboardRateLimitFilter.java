package in.honestmirror.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class PrivateDashboardRateLimitFilter extends OncePerRequestFilter {
  private final Map<String,Window> windows=new ConcurrentHashMap<>();
  @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
    if(!"/api/private/dashboard".equals(request.getRequestURI())&&!"/api/private/dashboard/access".equals(request.getRequestURI())){chain.doFilter(request,response);return;}
    String key=request.getRemoteAddr();
    long now=System.currentTimeMillis();
    Window window=windows.compute(key,(k,v)->v==null||now-v.start>=60_000?new Window(now,1):new Window(v.start,v.count+1));
    if(window.count>30){response.setStatus(429);response.setContentType("application/json");response.getWriter().write("{\"error\":\"Too many attempts\"}");return;}
    chain.doFilter(request,response);
  }
  private record Window(long start,int count){}
}
