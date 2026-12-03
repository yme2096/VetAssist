package com.vetassist.service;

import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.Instant;
import java.util.HexFormat;

@Service public class AccountActionService {
 private final AppUserRepository users; private final AccountActionTokenRepository tokens; private final PasswordEncoder passwords; private final RefreshSessionRepository sessions;
 private final EmailDeliveryService delivery; private final boolean requireVerification; private final String frontendUrl;
 public AccountActionService(AppUserRepository users,AccountActionTokenRepository tokens,PasswordEncoder passwords,RefreshSessionRepository sessions,
     EmailDeliveryService delivery,@Value("${vetassist.auth.require-email-verification:false}") boolean required,
     @Value("${vetassist.frontend-url}") String frontendUrl){
  this.users=users;this.tokens=tokens;this.passwords=passwords;this.sessions=sessions;this.delivery=delivery;this.requireVerification=required;this.frontendUrl=frontendUrl;
 }
 @Transactional public void issueVerification(AppUser user){ if(user.emailVerified)return; issue(user,"VERIFY_EMAIL", "Verify your VetAssist email", "/verify-email?token="); }
 @Transactional public void requestPasswordReset(String email){users.findByEmail(email.trim().toLowerCase(java.util.Locale.ROOT)).ifPresent(user->issue(user,"RESET_PASSWORD","Reset your VetAssist password","/reset-password?token="));}
 private void issue(AppUser user,String purpose,String subject,String path){tokens.deleteByUser_IdAndPurposeAndConsumedAtIsNull(user.id,purpose);byte[] bytes=new byte[32];new SecureRandom().nextBytes(bytes);String raw=HexFormat.of().formatHex(bytes);AccountActionToken t=new AccountActionToken();t.user=user;t.purpose=purpose;t.tokenHash=hash(raw);t.expiresAt=Instant.now().plusSeconds(purpose.equals("VERIFY_EMAIL")?86400:1800);tokens.save(t);
  delivery.enqueue(user.email,subject,"Use this one-time link within "+(purpose.equals("VERIFY_EMAIL")?"24 hours":"30 minutes")+":\n\n"+frontendUrl+path+raw+"\n\nIf you did not request this, ignore this message.");
 }
 @Transactional public void verify(String raw){AccountActionToken t=valid(raw,"VERIFY_EMAIL");t.user.emailVerified=true;t.consumedAt=Instant.now();}
 @Transactional public void resetPassword(String raw,String newPassword){if(newPassword==null||newPassword.length()<10||newPassword.length()>72)throw new IllegalArgumentException("Password must be between 10 and 72 characters");AccountActionToken t=valid(raw,"RESET_PASSWORD");t.user.passwordHash=passwords.encode(newPassword);t.user.emailVerified=true;t.consumedAt=Instant.now();sessions.findAllByUserIdAndRevokedFalse(t.user.id).forEach(s->s.revoked=true);}
 private AccountActionToken valid(String raw,String purpose){if(raw==null||raw.length()!=64)throw new IllegalArgumentException("This link is invalid or expired");AccountActionToken t=tokens.lockByTokenHashAndPurpose(hash(raw),purpose).orElseThrow(()->new IllegalArgumentException("This link is invalid or expired"));if(t.expiresAt.isBefore(Instant.now()))throw new IllegalArgumentException("This link is invalid or expired");return t;}
 public boolean verificationRequired(){return requireVerification;}
 private static String hash(String raw){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));}catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}}
}
