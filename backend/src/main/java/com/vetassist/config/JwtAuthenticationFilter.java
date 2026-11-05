package com.vetassist.config;
import com.vetassist.service.TokenService;
import com.vetassist.repository.AppUserRepository;
import jakarta.servlet.*;import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;import java.util.List;
@Component public class JwtAuthenticationFilter extends OncePerRequestFilter {
 private final TokenService tokens;private final AppUserRepository users;public JwtAuthenticationFilter(TokenService t,AppUserRepository u){tokens=t;users=u;}
 @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
  String h=request.getHeader("Authorization");if(h!=null&&h.startsWith("Bearer "))try{var claims=tokens.claims(h.substring(7));var user=users.findByEmail(claims.getSubject()).orElseThrow();String role=claims.get("role",String.class);if(user.active&&user.role.name().equals(role)){var auth=new UsernamePasswordAuthenticationToken(user.email,null,List.of(new SimpleGrantedAuthority("ROLE_"+role)));SecurityContextHolder.getContext().setAuthentication(auth);}}catch(Exception ignored){SecurityContextHolder.clearContext();}
  chain.doFilter(request,response);
 }
}
