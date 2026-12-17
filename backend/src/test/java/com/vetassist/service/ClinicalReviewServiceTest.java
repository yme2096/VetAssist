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
    private AppUser actor(UserRole role,String status) {
        AppUser u=new AppUser();u.id=1L;u.role=role;u.active=true;u.verificationStatus=status;u.professionalLicense="TEST-LICENSE";
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("synthetic@example.test",""));
        when(users.findByEmail("synthetic@example.test")).thenReturn(Optional.of(u));return u;
    }
    @Test void farmerCannotReadDraftsOrReview() {
        actor(UserRole.FARMER,"NOT_REQUIRED");
        assertThrows(AccessDeniedException.class,service::list);
        assertThrows(AccessDeniedException.class,()->service.review(1L,true,"review"));
        verifyNoInteractions(records);
    }
    @Test void unverifiedVetCannotApprove() {
        actor(UserRole.VETERINARIAN,"PENDING");
        assertThrows(AccessDeniedException.class,()->service.review(1L,true,"review"));
        verifyNoInteractions(records);
    }
    @Test void approvedProtocolLookupExcludesOtherSpeciesAndNeverQueriesMedicine() {
        ClinicalReviewRecord r=new ClinicalReviewRecord();r.species="Goat";r.contentJson="{}";
        when(records.findAllByRecordTypeAndStatusAndTopic("PROTOCOL","APPROVED","BLOAT")).thenReturn(List.of(r));
        Map<String,Object> result=service.precautions("BLOAT","Cow","te");
        assertEquals(List.of(),result.get("precautions"));
        verify(records).findAllByRecordTypeAndStatusAndTopic("PROTOCOL","APPROVED","BLOAT");
        verifyNoMoreInteractions(records);
    }
    @Test void onlyVerifiedVetsCanWithdrawApprovedVersions() {
        actor(UserRole.FARMER,"NOT_REQUIRED");
        assertThrows(AccessDeniedException.class,()->service.withdraw(1L,"Safety concern"));
        verifyNoInteractions(records);
    }
    @Test void withdrawalPreservesApprovalAndRemovesPublication() {
        AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");
        ClinicalReviewRecord r=new ClinicalReviewRecord();r.id=1L;r.status="APPROVED";r.submittedBy=vet;
        r.reviewedBy=vet;r.reviewerLicense="TEST-LICENSE";r.contentJson="{}";
        when(records.lock(1L)).thenReturn(Optional.of(r));when(records.save(r)).thenReturn(r);
        Map<String,Object> result=service.withdraw(1L,"Safety concern");
        assertEquals("WITHDRAWN",result.get("status"));assertEquals("SUPERSEDED",r.status);
        assertEquals("TEST-LICENSE",r.reviewerLicense);assertEquals(vet,r.withdrawnBy);
    }
    @Test void submitterCannotApproveOwnVersion() {
        AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");
        ClinicalReviewRecord r=new ClinicalReviewRecord();r.status="PENDING";r.submittedBy=vet;
        when(records.lock(1L)).thenReturn(Optional.of(r));
        assertThrows(AccessDeniedException.class,()->service.review(1L,true,"review"));
    }
}