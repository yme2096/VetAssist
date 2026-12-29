package com.vetassist.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import java.util.List;
@Configuration @EnableMethodSecurity
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
 @Bean org.springframework.boot.web.servlet.FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration(AuthRateLimitFilter filter){var registration=new org.springframework.boot.web.servlet.FilterRegistrationBean<>(filter);registration.setEnabled(false);return registration;}
 @Bean UserDetailsService userDetailsService(com.vetassist.repository.AppUserRepository users){return email->users.findByEmail(email).map(u->User.withUsername(u.email).password(u.passwordHash).roles(u.role.name()).disabled(!u.active).build()).orElseThrow(()->new org.springframework.security.core.userdetails.UsernameNotFoundException("User not found"));}
 @Bean CorsConfigurationSource corsConfigurationSource(@Value("${vetassist.allowed-origins:${vetassist.frontend-url}}") String frontend){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(java.util.Arrays.stream(frontend.split(",")).map(String::trim).filter(s->!s.isEmpty()).distinct().toList());c.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type","X-Guest-Session","X-Submission-Key","X-Guest-Request-Token","X-Request-ID","X-Guest-Check-Used"));c.setExposedHeaders(List.of("X-Request-ID"));UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/api/**",c);return s;}
 @Bean SecurityFilterChain filterChain(HttpSecurity http,JwtAuthenticationFilter jwt,AuthRateLimitFilter rateLimit)throws Exception{return http.csrf(csrf->csrf.disable()).cors(cors->{}).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).authorizeHttpRequests(a->a.requestMatchers("/api/auth/register/**","/api/auth/login","/api/auth/refresh","/api/auth/logout","/api/auth/verify-email","/api/auth/verification/request","/api/auth/password/forgot","/api/auth/password/reset","/api/health","/api/health/ready","/error").permitAll().requestMatchers(HttpMethod.GET,"/api/emergency-protocols/catalog").permitAll().requestMatchers(HttpMethod.POST,"/api/guest/health-cases/*/claim").hasRole("FARMER").requestMatchers(HttpMethod.POST,"/api/guest/health-cases").permitAll().requestMatchers(HttpMethod.GET,"/api/guest/health-cases/*","/api/guest/health-cases/*/reviewed-precautions").permitAll().requestMatchers(HttpMethod.POST,"/api/guest/health-cases/*/messages","/api/guest/health-cases/*/emergency-questions").permitAll().requestMatchers(HttpMethod.GET,"/api/vets/nearby","/api/vets/verified").permitAll().requestMatchers("/api/admin/**").hasRole("ADMIN").anyRequest().authenticated()).exceptionHandling(e->e.authenticationEntryPoint((req,res,ex)->{res.setStatus(401);res.setContentType("application/json");res.getWriter().write("{\"message\":\"Authentication required\"}");}).accessDeniedHandler((req,res,ex)->{res.setStatus(403);res.setContentType("application/json");res.getWriter().write("{\"message\":\"You do not have access to this resource\"}");})).addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class).addFilterBefore(rateLimit,JwtAuthenticationFilter.class).build();}
}
