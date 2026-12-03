package com.vetassist.service;

import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AccountActionServiceTest {
 @Test void verificationTokenIsHashedAndExpiresAndCanBeConsumedOnce(){
  var users=mock(AppUserRepository.class);var tokens=mock(AccountActionTokenRepository.class);var sessions=mock(RefreshSessionRepository.class);var delivery=mock(EmailDeliveryService.class);var password=new BCryptPasswordEncoder();
  var service=new AccountActionService(users,tokens,password,sessions,delivery,false,"https://app.example");
  AppUser user=new AppUser();user.id=4L;user.email="farmer@example.test";user.emailVerified=false;
  service.issueVerification(user);
  var cap=org.mockito.ArgumentCaptor.forClass(AccountActionToken.class);verify(tokens).save(cap.capture());
  AccountActionToken saved=cap.getValue();assertNotNull(saved.tokenHash);assertEquals(64,saved.tokenHash.length());assertFalse(saved.tokenHash.contains("https://"));assertTrue(saved.expiresAt.isAfter(Instant.now()));
  var body=org.mockito.ArgumentCaptor.forClass(String.class);verify(delivery).enqueue(eq(user.email),contains("Verify"),body.capture());String raw=body.getValue().split("token=")[1].split("\\s")[0];assertNotEquals(raw,saved.tokenHash);
  when(tokens.lockByTokenHashAndPurpose(saved.tokenHash,"VERIFY_EMAIL")).thenReturn(Optional.of(saved),Optional.empty());
  service.verify(raw);assertTrue(user.emailVerified);assertNotNull(saved.consumedAt);
  assertThrows(IllegalArgumentException.class,()->service.verify(raw));
 }

 @Test void passwordResetChangesHashAndRevokesAllRefreshSessions(){
  var users=mock(AppUserRepository.class);var tokens=mock(AccountActionTokenRepository.class);var sessions=mock(RefreshSessionRepository.class);var delivery=mock(EmailDeliveryService.class);var password=new BCryptPasswordEncoder();
  var service=new AccountActionService(users,tokens,password,sessions,delivery,false,"https://app.example");
  AppUser user=new AppUser();user.id=8L;user.email="f@example.test";user.emailVerified=false;user.passwordHash=password.encode("old-password-123");
  AccountActionToken token=new AccountActionToken();token.user=user;token.purpose="RESET_PASSWORD";token.expiresAt=Instant.now().plusSeconds(60);token.tokenHash="hash";
  when(tokens.lockByTokenHashAndPurpose(anyString(),eq("RESET_PASSWORD"))).thenReturn(Optional.of(token));
  RefreshSession session=new RefreshSession();session.userId=user.id;var sessionsList=java.util.List.of(session);when(sessions.findAllByUserIdAndRevokedFalse(user.id)).thenReturn(sessionsList);
  service.resetPassword("a".repeat(64),"new-password-456");
  assertTrue(password.matches("new-password-456",user.passwordHash));assertTrue(user.emailVerified);assertTrue(session.revoked);assertNotNull(token.consumedAt);
 }

 @Test void expiredOrShortPasswordResetIsRejected(){
  var users=mock(AppUserRepository.class);var tokens=mock(AccountActionTokenRepository.class);var sessions=mock(RefreshSessionRepository.class);var delivery=mock(EmailDeliveryService.class);
  var service=new AccountActionService(users,tokens,new BCryptPasswordEncoder(),sessions,delivery,false,"https://app.example");
  assertThrows(IllegalArgumentException.class,()->service.resetPassword("x".repeat(64),"tiny"));
  AccountActionToken expired=new AccountActionToken();expired.expiresAt=Instant.now().minusSeconds(1);
  when(tokens.lockByTokenHashAndPurpose(anyString(),eq("RESET_PASSWORD"))).thenReturn(Optional.of(expired));
  assertThrows(IllegalArgumentException.class,()->service.resetPassword("x".repeat(64),"long-password-123"));
 }
}
