package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ClinicalReviewServiceTest {
 private final ClinicalReviewRepository records=mock(ClinicalReviewRepository.class);
 private final AppUserRepository users=mock(AppUserRepository.class);
 private final ClinicalReviewService service=new ClinicalReviewService(records,users,new ObjectMapper());
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 private AppUser actor(UserRole role,String status){
  AppUser u=new AppUser();u.id=1L;u.role=role;u.active=true;u.verificationStatus=status;u.professionalLicense="TEST-LICENSE";
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("synthetic@example.test",""));
  when(users.findByEmail("synthetic@example.test")).thenReturn(Optional.of(u));return u;
 }
 @Test void farmerCannotReadOrReview(){actor(UserRole.FARMER,"NOT_REQUIRED");assertThrows(AccessDeniedException.class,service::list);
  assertThrows(AccessDeniedException.class,()->service.review(1L,true,"test"));verifyNoInteractions(records);}
 @Test void unverifiedVetCannotReview(){actor(UserRole.VETERINARIAN,"PENDING");assertThrows(AccessDeniedException.class,()->service.review(1L,true,"test"));verifyNoInteractions(records);}
 @Test void protocolCannotUseLegacyApproval(){actor(UserRole.VETERINARIAN,"VERIFIED");var r=new ClinicalReviewRecord();r.recordType="PROTOCOL";
  when(records.lock(1L)).thenReturn(Optional.of(r));assertThrows(IllegalArgumentException.class,()->service.decide(1L,true,"test","en"));}
 @Test void submitterCannotApproveMedicine(){AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");var r=new ClinicalReviewRecord();
  r.recordType="MEDICINE";r.status="PENDING";r.submittedBy=vet;when(records.lock(1L)).thenReturn(Optional.of(r));
  assertThrows(AccessDeniedException.class,()->service.review(1L,true,"test"));}
 @Test void withdrawalPreservesRecord(){AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");var r=new ClinicalReviewRecord();
  r.id=1L;r.status="APPROVED";r.submittedBy=vet;r.reviewedBy=vet;r.reviewerLicense="TEST";r.contentJson="{}";
  when(records.lock(1L)).thenReturn(Optional.of(r));when(records.save(r)).thenReturn(r);
  assertEquals("WITHDRAWN",service.withdraw(1L,"test").get("status"));assertEquals("SUPERSEDED",r.status);assertEquals(vet,r.withdrawnBy);}
}
