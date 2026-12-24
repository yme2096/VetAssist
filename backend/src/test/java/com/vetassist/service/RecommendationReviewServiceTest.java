package com.vetassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RecommendationReviewServiceTest {
 final ClinicalReviewRepository protocols=mock(ClinicalReviewRepository.class);
 final ClinicalRecommendationReviewRepository reviews=mock(ClinicalRecommendationReviewRepository.class);
 final AppUserRepository users=mock(AppUserRepository.class);
 final ObjectMapper json=new ObjectMapper();
 final RecommendationReviewService service=new RecommendationReviewService(protocols,reviews,users,json);
 final String key="00000000-0000-0000-0000-000000000001";
 AppUser vet;ClinicalReviewRecord record;
 Map<String,Object> item(){
  return new LinkedHashMap<>(Map.of("key",key,"title","Synthetic item","instructionsEn","Test wording",
   "instructionsTe","పరీక్ష","contraindicationsEn","Test contraindication","contraindicationsTe","పరీక్ష పరిమితి",
   "restrictionsEn","Test restriction","restrictionsTe","పరీక్ష నియమం","sources",List.of("https://example.test/source")));
 }
 @BeforeEach void setup() throws Exception {
  vet=new AppUser();vet.id=1L;vet.role=UserRole.VETERINARIAN;vet.active=true;vet.verificationStatus="VERIFIED";vet.professionalLicense="TEST";
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("test@example.test",""));
  when(users.findByEmail("test@example.test")).thenReturn(Optional.of(vet));
  record=new ClinicalReviewRecord();record.id=3L;record.recordType="PROTOCOL";record.status="PENDING";record.topic="BLOAT";
  record.species="Cow";record.version=1;record.seriesId=UUID.randomUUID();record.submittedBy=new AppUser();record.submittedBy.id=2L;
  record.contentJson=json.writeValueAsString(Map.of("recommendations",List.of(item())));
  when(protocols.lock(3L)).thenReturn(Optional.of(record));
 }
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 ClinicalRecommendationReview decision(String lang,String status){
  var d=new ClinicalRecommendationReview();d.protocol=record;d.recommendationKey=key;d.language=lang;d.decision=status;
  d.reviewer=vet;d.reviewerLicense="TEST";d.reviewedAt=Instant.now();d.note="Synthetic review";return d;
 }
 @Test void requiresVerifiedIndependentReviewer(){
  vet.verificationStatus="PENDING";assertThrows(AccessDeniedException.class,()->service.decide(3L,key,"en",true,"test"));
  vet.verificationStatus="VERIFIED";record.submittedBy=vet;
  assertThrows(AccessDeniedException.class,()->service.decide(3L,key,"en",true,"test"));verify(reviews,never()).save(any());
 }
 @Test void recordsEachLanguageAndRequiresBothBeforePublishing(){
  service.decide(3L,key,"en",true,"English checked");verify(reviews).save(argThat(d->d.language.equals("en")&&d.reviewerLicense.equals("TEST")));
  when(reviews.findAllByProtocol_Id(3L)).thenReturn(List.of(decision("en","APPROVED")));
  assertThrows(IllegalArgumentException.class,()->service.publish(3L,"test",true));
  when(reviews.findAllByProtocol_Id(3L)).thenReturn(List.of(decision("en","APPROVED"),decision("te","APPROVED")));
  assertThrows(IllegalArgumentException.class,()->service.publish(3L,"test",false));
  service.publish(3L,"test",true);assertEquals("APPROVED",record.status);
 }
 @Test void publishesExactBilingualTextAndExcludesRejectedOrWithdrawn(){
  record.status="APPROVED";record.reviewedBy=vet;record.reviewerLicense="TEST";record.reviewedAt=Instant.now();
  when(protocols.findAllByRecordTypeAndStatusAndTopic("PROTOCOL","APPROVED","BLOAT")).thenReturn(List.of(record));
  when(reviews.findAllByProtocol_Id(3L)).thenReturn(List.of(decision("en","APPROVED"),decision("te","REJECTED")));
  assertEquals(List.of(),service.precautions("BLOAT","Cow","en").get("recommendations"));
  when(reviews.findAllByProtocol_Id(3L)).thenReturn(List.of(decision("en","APPROVED"),decision("te","APPROVED")));
  var result=service.precautions("BLOAT","Cow","te");assertEquals("పరీక్ష",((Map<?,?>)((List<?>)result.get("recommendations")).getFirst()).get("instructions"));
  assertEquals(List.of(),service.precautions("BLOAT","Goat","te").get("recommendations"));
  record.withdrawnAt=Instant.now();assertEquals(List.of(),service.precautions("BLOAT","Cow","en").get("recommendations"));
 }
 @Test void rejectsLegacyOrUnsafeDrafts(){
  assertThrows(IllegalArgumentException.class,()->RecommendationReviewService.validateProtocol(Map.of("instructionsEn","legacy")));
  var bad=item();bad.put("instructionsEn","Give 10 mg by injection");
  assertThrows(IllegalArgumentException.class,()->RecommendationReviewService.validateProtocol(Map.of("recommendations",List.of(bad))));
  var noSource=item();noSource.put("sources",List.of("http://example.test"));
  assertThrows(IllegalArgumentException.class,()->RecommendationReviewService.validateProtocol(Map.of("recommendations",List.of(noSource))));
 }
 @Test void recordedDecisionCannotBeOverwritten(){
  when(reviews.findAllByProtocol_Id(3L)).thenReturn(List.of(decision("en","APPROVED")));
  assertThrows(IllegalArgumentException.class,()->service.decide(3L,key,"en",false,"changed"));verify(reviews,never()).save(any());
 }
}
