package com.vetassist.service;
import com.vetassist.dto.*;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.NoSuchElementException;
import org.springframework.jdbc.core.JdbcTemplate;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

@Service public class AuthService {
 private final AppUserRepository users; private final RefreshSessionRepository sessions; private final PasswordEncoder passwords; private final TokenService tokens; private final JdbcTemplate jdbc; private final SecureRandom random=new SecureRandom(); private final AccountActionService accountActions;
 @PersistenceContext private EntityManager entityManager;
 public AuthService(AppUserRepository u,RefreshSessionRepository s,PasswordEncoder p,TokenService t,JdbcTemplate jdbc,AccountActionService actions){users=u;sessions=s;passwords=p;tokens=t;this.jdbc=jdbc;this.accountActions=actions;}
 @Transactional public AuthResponse register(RegisterRequest r,UserRole role){String email=normalize(r.email());if(users.existsByEmail(email))throw new IllegalArgumentException("An account with this email already exists");AppUser u=new AppUser();u.fullName=r.fullName().trim();u.email=email;u.phone=r.phone();u.passwordHash=passwords.encode(r.password());u.role=role;if(role==UserRole.VETERINARIAN)u.verificationStatus="PENDING";users.save(u);accountActions.issueVerification(u);return accountActions.verificationRequired()?null:issue(u);}
 @Transactional public AuthResponse login(LoginRequest r){AppUser u=users.findByEmail(normalize(r.email())).orElseThrow(()->new IllegalArgumentException("Email or password is incorrect"));if(!u.active||!passwords.matches(r.password(),u.passwordHash)||(accountActions.verificationRequired()&&!u.emailVerified))throw new IllegalArgumentException("Email or password is incorrect, or the email address is not verified");return issue(u);}
 @Transactional public AuthResponse refresh(String raw){if(raw==null||raw.isBlank())throw new IllegalArgumentException("Refresh session is invalid or expired");var ids=jdbc.query("SELECT id FROM refresh_sessions WHERE token_hash = ? AND revoked = false FOR UPDATE",(rs,row)->rs.getLong(1),hash(raw));if(ids.isEmpty())throw new IllegalArgumentException("Refresh session is invalid or expired");RefreshSession session=entityManager.find(RefreshSession.class,ids.get(0),LockModeType.PESSIMISTIC_WRITE);if(session==null)throw new IllegalArgumentException("Refresh session is invalid or expired");Long ownerId=session.userId;AppUser activeUser=users.findById(ownerId).orElseThrow(()->new IllegalArgumentException("Refresh session is invalid or expired"));if(session.expiresAt.isBefore(Instant.now())||!activeUser.active)throw new IllegalArgumentException("Refresh session is invalid or expired");session.revoked=true;sessions.saveAndFlush(session);return issue(activeUser,ownerId);}
 @Transactional public void logout(String raw){if(raw==null||raw.isBlank())return;sessions.findByTokenHashAndRevokedFalse(hash(raw)).ifPresent(s->s.revoked=true);}
 private AuthResponse issue(AppUser user){return issue(user,user.id);}
 private AuthResponse issue(AppUser user,Long ownerId){byte[] b=new byte[48];random.nextBytes(b);String refresh=HexFormat.of().formatHex(b);RefreshSession s=new RefreshSession();s.userId=ownerId;s.tokenHash=hash(refresh);s.expiresAt=Instant.now().plusSeconds(30L*24*60*60);sessions.save(s);return new AuthResponse(tokens.createAccessToken(user),refresh,tokens.expiresIn(),new AuthResponse.UserInfo(ownerId,user.fullName,user.email,user.phone,user.role));}
 private String normalize(String email){return email.trim().toLowerCase(java.util.Locale.ROOT);}
 private String hash(String token){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
