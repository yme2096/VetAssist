package com.vetassist;

import com.vetassist.entity.*;
import com.vetassist.repository.AppUserRepository;
import com.vetassist.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.Duration;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="vetassist.auth.rate-limit=1000")
class ClinicalApprovalIntegrationTest {
 @Autowired AppUserRepository users;
 @Autowired ClinicalReviewService drafts;
 @Autowired RecommendationReviewService reviews;
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 AppUser user(UserRole role){
  AppUser u=new AppUser();u.email=UUID.randomUUID()+"@example.test";u.fullName="Synthetic test";
  u.passwordHash="synthetic-not-a-login";u.role=role;
  if(role==UserRole.VETERINARIAN){u.verificationStatus="VERIFIED";u.professionalLicense="TEST-ONLY";}
  return users.save(u);
 }
 void signIn(AppUser u){SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(u.email,""));}
 @Test void protectedBloatTemplateIsValidAndNeverPublishedAutomatically(){
  AppUser admin=user(UserRole.ADMIN);signIn(admin);
  var template=drafts.bloatTemplate();
  @SuppressWarnings("unchecked") var content=(Map<String,Object>)template.get("content");
  var items=RecommendationReviewService.validateProtocol(content);
  assertEquals(6,items.size());
  assertEquals(5,items.stream().map(i->i.get("category")).distinct().count());
  assertTrue(((List<?>)reviews.catalog(Duration.ofHours(6)).get("entries")).isEmpty());
  AppUser farmer=user(UserRole.FARMER);signIn(farmer);
  assertThrows(org.springframework.security.access.AccessDeniedException.class,drafts::bloatTemplate);
 }
 @Test void correctedVersionPublishesOnlyExactIndividuallyReviewedText(){
  AppUser admin=user(UserRole.ADMIN),vet=user(UserRole.VETERINARIAN);signIn(admin);
  String key=UUID.randomUUID().toString();
  Map<String,Object> item=new LinkedHashMap<>(Map.of("key",key,"title","Synthetic test",
   "instructionsEn","Synthetic wording","instructionsTe","పరీక్ష","contraindicationsEn","Test limit",
   "contraindicationsTe","పరీక్ష పరిమితి","restrictionsEn","Test restriction","restrictionsTe","పరీక్ష నియమం",
   "sources",List.of("https://example.test/reference"),"category","OBSERVE"));
  var draft=new ClinicalReviewService.Draft("PROTOCOL","BLOAT","Cow","Synthetic draft",Map.of("recommendations",List.of(item)));
  long original=((Number)drafts.submit(draft).get("id")).longValue();signIn(vet);
  item.put("instructionsEn","Corrected synthetic wording");
  long corrected=((Number)drafts.correct(original,draft).get("id")).longValue();
  reviews.decide(corrected,key,"en",true,"English checked");
  reviews.decide(corrected,key,"te",true,"Telugu checked");
  assertTrue(((List<?>)reviews.precautions("BLOAT","Cow","en").get("recommendations")).isEmpty());
  reviews.publish(corrected,"Publish synthetic test only",true);
  var result=(List<?>)reviews.precautions("BLOAT","Cow","en").get("recommendations");
  assertEquals(1,result.size());assertEquals("Corrected synthetic wording",((Map<?,?>)result.getFirst()).get("instructions"));
  assertEquals("OBSERVE",((Map<?,?>)result.getFirst()).get("category"));
  assertEquals(2,((List<?>)reviews.catalog(Duration.ofHours(6)).get("entries")).size());
  drafts.withdraw(corrected,"Synthetic withdrawal");
  assertTrue(((List<?>)reviews.precautions("BLOAT","Cow","te").get("recommendations")).isEmpty());
 }
}
