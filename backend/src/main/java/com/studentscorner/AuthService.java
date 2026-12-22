package com.studentscorner;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import java.security.*;import java.nio.charset.StandardCharsets;import java.time.*;import java.util.*;
@Service class AuthService {
 private final Users users;private final Tokens tokens;private final PasswordEncoder passwords;
 AuthService(Users users,Tokens tokens,PasswordEncoder passwords){this.users=users;this.tokens=tokens;this.passwords=passwords;}
 static String hash(String s){try{byte[] h=MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));return HexFormat.of().formatHex(h);}catch(Exception e){throw new IllegalStateException(e);}}
 AppUser current(){Object p=SecurityContextHolder.getContext().getAuthentication()==null?null:SecurityContextHolder.getContext().getAuthentication().getPrincipal();if(p instanceof AppUser u)return u;throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Login required");}
 AppUser require(String role){AppUser u=current();if(!u.role.equals(role))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Wrong role");return u;}
 AppUser create(String email,String pwd,String name,String role,boolean demo){
  email=email==null?"":email.trim().toLowerCase(Locale.ROOT);
  if(!email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")||pwd==null||pwd.length()<10||pwd.length()>128||name==null||name.isBlank()||name.length()>80)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Enter valid email, name and password (10-128 characters)");
  if(users.findByEmailIgnoreCase(email).isPresent())throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
  AppUser u=new AppUser();u.email=email;u.passwordHash=passwords.encode(pwd);u.displayName=name;u.role=role;u.demo=demo;return users.save(u);
 }
 Map<String,Object> login(String email,String pwd){AppUser u=users.findByEmailIgnoreCase(email==null?"":email.trim()).orElse(null);
  if(u==null||pwd==null||!passwords.matches(pwd,u.passwordHash))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");
  byte[] buf=new byte[32];new SecureRandom().nextBytes(buf);String raw=HexFormat.of().formatHex(buf);
  SessionToken t=new SessionToken();t.tokenHash=hash(raw);t.user=u;t.expiresAt=Instant.now().plusSeconds(8*3600);tokens.save(t);
  return Map.of("token",raw,"role",u.role,"name",u.displayName,"email",u.email,"expiresAt",t.expiresAt);
 }
 void logout(String token){if(token!=null&&token.startsWith("Bearer "))tokens.deleteById(hash(token.substring(7)));}
}
