package com.studentscorner;
import jakarta.servlet.*;import jakarta.servlet.http.*;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.*;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.time.Instant;import java.util.*;
@Configuration class SecurityConfig {
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder(12);}
 @Bean SecurityFilterChain chain(HttpSecurity h,TokenFilter filter)throws Exception{
  return h.csrf(c->c.disable()).cors(c->c.disable()).httpBasic(c->c.disable()).formLogin(c->c.disable())
  .sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  .authorizeHttpRequests(a->a.requestMatchers("/","/index.html","/style.css","/app.js","/favicon.ico","/api/auth/login","/api/auth/register","/api/restaurants","/api/restaurants/*/menu").permitAll().anyRequest().authenticated())
  .addFilterBefore(filter,UsernamePasswordAuthenticationFilter.class).build(); }
}
@Component class TokenFilter extends OncePerRequestFilter{
 private final Tokens tokens;
 TokenFilter(Tokens tokens){this.tokens=tokens;}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  String h=req.getHeader("Authorization");
  if(h!=null && h.startsWith("Bearer ")){
   String hash=AuthService.hash(h.substring(7));
   tokens.findById(hash).filter(t->t.expiresAt.isAfter(Instant.now())).ifPresent(t->{
    AppUser u=t.user;Authentication a=new UsernamePasswordAuthenticationToken(u,null,List.of(new SimpleGrantedAuthority("ROLE_"+u.role)));
    SecurityContextHolder.getContext().setAuthentication(a);
   });
  }
  chain.doFilter(req,res);
 }
}
