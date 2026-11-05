package com.vetassist.service;
import com.vetassist.entity.AppUser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
@Service
public class TokenService {
 private final SecretKey key; private final long accessMinutes;
 public TokenService(@Value("${vetassist.jwt-secret}") String secret,@Value("${vetassist.access-token-minutes:15}") long accessMinutes){if(secret.getBytes(StandardCharsets.UTF_8).length<32)throw new IllegalArgumentException("JWT_SECRET must contain at least 32 bytes");this.key=Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));this.accessMinutes=accessMinutes;}
 public String createAccessToken(AppUser user){Instant now=Instant.now();return Jwts.builder().subject(user.email).claim("role",user.role.name()).issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(accessMinutes*60))).signWith(key).compact();}
 public String subject(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();}
 public io.jsonwebtoken.Claims claims(String token){return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();}
 public long expiresIn(){return accessMinutes*60;}
}
