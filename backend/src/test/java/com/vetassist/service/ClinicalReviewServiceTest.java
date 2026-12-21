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
    @Test void onlyDocumentedCurrentVersionsArePublishedInTheRequestedLanguage() throws Exception {
        var r=new ClinicalReviewRecord();r.species="Cow";r.status="APPROVED";r.title="Synthetic record";r.version=4;
        r.submittedBy=new AppUser();r.submittedBy.id=2L;r.reviewedBy=new AppUser();r.reviewedBy.id=3L;
        r.reviewerLicense="TEST-ONLY";r.reviewedAt=java.time.Instant.EPOCH;
        r.contentJson=new ObjectMapper().writeValueAsString(Map.of("instructionsEn","Test A","instructionsTe","పరీక్ష ఒకటి",
            "contraindicationsEn","Test B","contraindicationsTe","పరీక్ష రెండు","sources",List.of("https://example.test/source")));
        when(records.findAllByRecordTypeAndStatusAndTopic("PROTOCOL","APPROVED","BLOAT")).thenReturn(List.of(r));
        assertEquals(List.of("Test A","Test B"),service.precautions("BLOAT","Cow","en").get("precautions"));
        var te=service.precautions("BLOAT","Cow","te");
        assertEquals(List.of("పరీక్ష ఒకటి","పరీక్ష రెండు"),te.get("precautions"));
        assertTrue(te.get("sources").toString().contains("v4"));
        r.withdrawnAt=java.time.Instant.now();
        assertEquals(List.of(),service.precautions("BLOAT","Cow","en").get("precautions"));
        r.withdrawnAt=null;r.reviewerLicense="";
        assertEquals(List.of(),service.precautions("BLOAT","Cow","te").get("precautions"));
    }
    @Test void publicCatalogContainsOnlyCurrentDocumentedProtocols() {
        ClinicalReviewRecord good=new ClinicalReviewRecord();good.id=10L;good.version=3;good.topic="BLOAT";good.species="Cow";
        good.title="Synthetic";good.status="APPROVED";good.reviewedAt=java.time.Instant.now();good.reviewerLicense="TEST";
        good.submittedBy=new AppUser();good.submittedBy.id=2L;good.reviewedBy=new AppUser();good.reviewedBy.id=3L;
        good.contentJson="{\"instructionsEn\":\"Synthetic instruction\",\"contraindicationsEn\":\"Synthetic restriction\",\"sources\":[\"https://example.test/source\"]}";
        ClinicalReviewRecord withdrawn=new ClinicalReviewRecord();withdrawn.status="APPROVED";withdrawn.topic="BLOAT";withdrawn.withdrawnAt=java.time.Instant.now();
        when(records.findAllByRecordTypeAndStatus("PROTOCOL","APPROVED")).thenReturn(List.of(good,withdrawn));
        var catalog=service.publicCatalog(java.time.Duration.ofHours(6));
        var entries=(List<?>)catalog.get("entries");
        assertEquals(1,entries.size());assertEquals("en",((Map<?,?>)entries.getFirst()).get("language"));
        assertFalse(((Map<?,?>)entries.getFirst()).containsKey("reviewerLicense"));
    }
    @Test void protocolRequiresBothLanguageReviewsBeforePublication() {
        AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");
        ClinicalReviewRecord r=new ClinicalReviewRecord();r.id=1L;r.status="PENDING";r.recordType="PROTOCOL";
        r.seriesId=UUID.randomUUID();r.contentJson="{}";r.submittedBy=new AppUser();r.submittedBy.id=2L;
        when(records.lock(1L)).thenReturn(Optional.of(r));when(records.save(r)).thenReturn(r);
        service.decide(1L,true,"English checked","en");
        assertEquals("PENDING",r.status);assertEquals(vet,r.reviewEnBy);assertNull(r.reviewTeAt);
        service.decide(1L,true,"Telugu checked","te");
        assertEquals("APPROVED",r.status);assertEquals(vet,r.reviewTeBy);
    }
    @Test void submitterCannotApproveOwnVersion() {
        AppUser vet=actor(UserRole.VETERINARIAN,"VERIFIED");
        ClinicalReviewRecord r=new ClinicalReviewRecord();r.status="PENDING";r.submittedBy=vet;
        when(records.lock(1L)).thenReturn(Optional.of(r));
        assertThrows(AccessDeniedException.class,()->service.review(1L,true,"review"));
    }
}
