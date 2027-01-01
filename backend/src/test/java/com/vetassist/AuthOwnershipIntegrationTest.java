package com.vetassist;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import java.util.*;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.vetassist.entity.AppUser;
import com.vetassist.entity.Consultation;
import com.vetassist.repository.AppUserRepository;
import com.vetassist.repository.HealthAssessmentRepository;
import com.vetassist.repository.VeterinaryKnowledgeSourceRepository;
import com.vetassist.service.KnowledgeRetrievalService;
import com.vetassist.dto.AssessmentRequest;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties="vetassist.auth.rate-limit=1000")
class AuthOwnershipIntegrationTest {
 private static final String TEST_FARMER_PASSWORD = "Farm-" + UUID.randomUUID().toString().replace("-", "") + "Aa1!";
 private static final String TEST_VET_PASSWORD = "Vet-" + UUID.randomUUID().toString().replace("-", "") + "Aa1!";
 @Autowired TestRestTemplate http;
 @Autowired AppUserRepository users;
 @Autowired PasswordEncoder passwords;
 @Autowired HealthAssessmentRepository assessments;
 @Autowired VeterinaryKnowledgeSourceRepository knowledgeSources;
 @Autowired KnowledgeRetrievalService knowledgeRetrieval;
 @Autowired com.vetassist.service.KnowledgeSourceService knowledgeSourceService;
 @Autowired com.vetassist.repository.VeterinaryKnowledgeChunkRepository knowledgeChunks;
 @Autowired com.vetassist.service.CareRecordService careRecords;
 @Autowired com.vetassist.repository.ConsultationRepository consultationRepository;
 @Autowired com.vetassist.repository.RefreshSessionRepository refreshSessions;
 @Autowired org.springframework.jdbc.core.JdbcTemplate jdbc;
 @Autowired com.vetassist.repository.SecurityEventRepository securityEventRepository;
 @org.springframework.beans.factory.annotation.Value("${vetassist.jwt-secret}") String jwtSecret;
 @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
 @Test void farmerAccountsAreIsolatedAndApiRequiresAuthentication() throws Exception {
  String suffix=UUID.randomUUID().toString();
  Map<String,Object> first=register("first-"+suffix+"@example.test");
  String firstToken=(String)first.get("accessToken");
  AppUser registered=users.findByEmail("first-"+suffix+"@example.test").orElseThrow();assertNotEquals(TEST_FARMER_PASSWORD,registered.passwordHash);assertTrue(registered.passwordHash.startsWith("$2a$"));var storedRefresh=refreshSessions.findAll().stream().filter(s->s.userId.equals(registered.id)&&!s.revoked).findFirst().orElseThrow();assertNotEquals(first.get("refreshToken"),storedRefresh.tokenHash);assertEquals(64,storedRefresh.tokenHash.length());assertFalse(first.containsKey("passwordHash"));
  HttpHeaders h=new HttpHeaders();h.setBearerAuth(firstToken);h.setContentType(MediaType.APPLICATION_JSON);
  assertEquals(HttpStatus.FORBIDDEN,http.exchange("/api/veterinarian/verification",HttpMethod.GET,new HttpEntity<>(h),String.class).getStatusCode());
  ResponseEntity<Map> create=http.exchange("/api/animals",HttpMethod.POST,new HttpEntity<>(Map.of("name","Lakshmi","animalType","Cow"),h),Map.class);
  assertEquals(HttpStatus.CREATED,create.getStatusCode());
  ResponseEntity<List> own=http.exchange("/api/animals",HttpMethod.GET,new HttpEntity<>(h),List.class);
  assertEquals(1,own.getBody().size());
  Long animalId=((Number)((Map)own.getBody().get(0)).get("id")).longValue();String scheduled=java.time.Instant.now().plus(java.time.Duration.ofDays(2)).toString();
  ResponseEntity<Map> assessment=http.exchange("/api/health-assessments",HttpMethod.POST,new HttpEntity<>(Map.of("animalType","Cow","animalName","Lakshmi","animalId",animalId,"symptoms",List.of("Cough"),"description","Mild cough","duration","ONE_TO_3_DAYS","language","en"),h),Map.class);assertEquals(HttpStatus.CREATED,assessment.getStatusCode());Long assessmentId=((Number)assessment.getBody().get("id")).longValue();ResponseEntity<Map> savedAssessment=http.exchange("/api/health-assessments/"+assessmentId,HttpMethod.GET,new HttpEntity<>(h),Map.class);assertEquals(HttpStatus.OK,savedAssessment.getStatusCode());assertEquals(List.of("Cough"),savedAssessment.getBody().get("symptoms"));assertEquals(animalId,((Number)savedAssessment.getBody().get("animalId")).longValue());
  ResponseEntity<Map> care=http.exchange("/api/care-records",HttpMethod.POST,new HttpEntity<>(Map.of("animalId",animalId,"recordType","VACCINATION","title","Vet recommended vaccination","scheduledAt",scheduled),h),Map.class);assertEquals(HttpStatus.CREATED,care.getStatusCode());careRecords.generateReminders();ResponseEntity<List> notifications=http.exchange("/api/notifications",HttpMethod.GET,new HttpEntity<>(h),List.class);assertFalse(notifications.getBody().isEmpty());
  ResponseEntity<Map> farm=http.exchange("/api/farms",HttpMethod.PUT,new HttpEntity<>(Map.of("name","Green Farm","village","Anantapur","state","Andhra Pradesh"),h),Map.class);
  assertEquals("Green Farm",farm.getBody().get("name"));
  Map<String,Object> second=register("second-"+suffix+"@example.test");HttpHeaders other=new HttpHeaders();other.setBearerAuth((String)second.get("accessToken"));
  String photoUrl="/api/animals/"+animalId+"/photo";
  var png=new java.io.ByteArrayOutputStream();
  javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(12,9,java.awt.image.BufferedImage.TYPE_INT_RGB),"png",png);
  var multipart=new LinkedMultiValueMap<String,Object>();
  multipart.add("file",new ByteArrayResource(png.toByteArray()) {public String getFilename(){return "synthetic.png";}});
  var uploadHeaders=new HttpHeaders();uploadHeaders.setBearerAuth(firstToken);uploadHeaders.setContentType(MediaType.MULTIPART_FORM_DATA);
  assertEquals(HttpStatus.NO_CONTENT,http.postForEntity(photoUrl,new HttpEntity<>(multipart,uploadHeaders),String.class).getStatusCode());
  var picture=http.exchange(photoUrl,HttpMethod.GET,new HttpEntity<>(h),byte[].class);
  assertEquals(HttpStatus.OK,picture.getStatusCode());
  assertEquals(MediaType.IMAGE_PNG,picture.getHeaders().getContentType());
  assertEquals(HttpStatus.NOT_FOUND,http.exchange(photoUrl,HttpMethod.GET,new HttpEntity<>(other),String.class).getStatusCode());
  var privatePhotos=http.exchange("/api/animals/photo-availability",HttpMethod.GET,new HttpEntity<>(other),Map.class);
  assertEquals(List.of(),privatePhotos.getBody().get("animalIds"));
  assertEquals(HttpStatus.NO_CONTENT,http.exchange(photoUrl,HttpMethod.DELETE,new HttpEntity<>(h),String.class).getStatusCode());
  assertEquals(HttpStatus.NOT_FOUND,http.exchange(photoUrl,HttpMethod.GET,new HttpEntity<>(h),String.class).getStatusCode());
  ResponseEntity<List> separate=http.exchange("/api/animals",HttpMethod.GET,new HttpEntity<>(other),List.class);
  assertTrue(separate.getBody().isEmpty());
  ResponseEntity<String> noFarm=http.exchange("/api/farms",HttpMethod.GET,new HttpEntity<>(other),String.class);
  assertEquals(HttpStatus.NOT_FOUND,noFarm.getStatusCode());
  ResponseEntity<String> anonymous=http.getForEntity("/api/animals",String.class);
  assertEquals(HttpStatus.UNAUTHORIZED,anonymous.getStatusCode());
  HttpHeaders blockedOrigin=new HttpHeaders();blockedOrigin.setOrigin("https://untrusted.example");blockedOrigin.setAccessControlRequestMethod(HttpMethod.GET);ResponseEntity<String> blockedCors=http.exchange("/api/animals",HttpMethod.OPTIONS,new HttpEntity<>(blockedOrigin),String.class);assertFalse(blockedCors.getHeaders().containsKey(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));HttpHeaders allowedOrigin=new HttpHeaders();allowedOrigin.setOrigin("http://localhost:5173");allowedOrigin.setAccessControlRequestMethod(HttpMethod.GET);ResponseEntity<String> allowedCors=http.exchange("/api/animals",HttpMethod.OPTIONS,new HttpEntity<>(allowedOrigin),String.class);assertEquals("http://localhost:5173",allowedCors.getHeaders().getFirst(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
  HttpHeaders invalidJwt=new HttpHeaders();invalidJwt.setBearerAuth("not-a-signed-token");assertEquals(HttpStatus.UNAUTHORIZED,http.exchange("/api/animals",HttpMethod.GET,new HttpEntity<>(invalidJwt),String.class).getStatusCode());java.time.Instant now=java.time.Instant.now();String expiredJwt=io.jsonwebtoken.Jwts.builder().subject("first-"+suffix+"@example.test").issuedAt(java.util.Date.from(now.minusSeconds(120))).expiration(java.util.Date.from(now.minusSeconds(60))).signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8))).compact();HttpHeaders expiredHeaders=new HttpHeaders();expiredHeaders.setBearerAuth(expiredJwt);assertEquals(HttpStatus.UNAUTHORIZED,http.exchange("/api/animals",HttpMethod.GET,new HttpEntity<>(expiredHeaders),String.class).getStatusCode());
  Map<String,Object> login=http.postForObject("/api/auth/login",Map.of("email","first-"+suffix+"@example.test","password",TEST_FARMER_PASSWORD),Map.class);
  assertNotNull(login.get("accessToken"));
  Map<String,Object> rotated=http.postForObject("/api/auth/refresh",Map.of("refreshToken",first.get("refreshToken")),Map.class);
  assertNotEquals(first.get("refreshToken"),rotated.get("refreshToken"));
  ResponseEntity<String> reused=http.postForEntity("/api/auth/refresh",Map.of("refreshToken",first.get("refreshToken")),String.class);
  assertEquals(HttpStatus.UNAUTHORIZED,reused.getStatusCode(),String.valueOf(reused.getBody()));
  ResponseEntity<String> unverifiedDoctor=http.postForEntity("/api/auth/register/veterinarian",Map.of("fullName","Doctor","email","vet-"+suffix+"@example.test","password",TEST_FARMER_PASSWORD),String.class);
  Map vet= new com.fasterxml.jackson.databind.ObjectMapper().readValue(unverifiedDoctor.getBody(),Map.class);
  HttpHeaders doctorHeaders=new HttpHeaders();doctorHeaders.setBearerAuth((String)vet.get("accessToken"));
  ResponseEntity<String> denied=http.exchange("/api/animals",HttpMethod.GET,new HttpEntity<>(doctorHeaders),String.class);
  assertEquals(HttpStatus.FORBIDDEN,denied.getStatusCode());
 }
 @Test void refreshRotationLogoutExpiryAndUnauthorizedRequestsAreEnforced() throws Exception {
  String email="refresh-"+UUID.randomUUID()+"@example.test";Map<String,Object> created=register(email);String original=(String)created.get("refreshToken");
  Map<String,Object> rotated=http.postForObject("/api/auth/refresh",Map.of("refreshToken",original),Map.class);assertNotNull(rotated.get("refreshToken"),rotated.toString());assertNotEquals(original,rotated.get("refreshToken"));assertEquals("FARMER",((Map)rotated.get("user")).get("role"));
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/refresh",Map.of("refreshToken",original),String.class).getStatusCode());
  assertEquals(HttpStatus.NO_CONTENT,http.postForEntity("/api/auth/logout",Map.of("refreshToken",rotated.get("refreshToken")),String.class).getStatusCode());
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/refresh",Map.of("refreshToken",rotated.get("refreshToken")),String.class).getStatusCode());
  Map<String,Object> login=http.postForObject("/api/auth/login",Map.of("email",email,"password",TEST_FARMER_PASSWORD),Map.class);String expiring=(String)login.get("refreshToken");Long userId=users.findByEmail(email).orElseThrow().id;
  var session=refreshSessions.findAll().stream().filter(s->s.userId.equals(userId)&&s.tokenHash.equals(refreshHash(expiring))).findFirst().orElseThrow();session.expiresAt=java.time.Instant.now().minusSeconds(1);refreshSessions.saveAndFlush(session);
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/refresh",Map.of("refreshToken",expiring),String.class).getStatusCode());
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/refresh",Map.of("refreshToken","unknown-token"),String.class).getStatusCode());
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/refresh",Map.of(),String.class).getStatusCode());
  String failEmail="failed-"+UUID.randomUUID()+"@example.test";assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/login",Map.of("email",failEmail,"password",TEST_FARMER_PASSWORD),String.class).getStatusCode());String emailHash=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(failEmail.getBytes(java.nio.charset.StandardCharsets.UTF_8)));assertTrue(securityEventRepository.countByEventTypeAndSubjectHash("LOGIN_FAILED",emailHash)>0);
 }
 @Test void emailVerificationAndPasswordRecoveryUseSingleUseTokensAndRevokeRefreshSessions(){
  String email="recovery-"+UUID.randomUUID()+"@example.test";Map<String,Object> registration=register(email);Long userId=users.findByEmail(email).orElseThrow().id;
  String verification=decryptOutbox(jdbc.queryForObject("select body from email_outbox where recipient=? order by id desc limit 1",String.class,email)).split("token=")[1].split("\\s")[0];
  assertEquals(HttpStatus.OK,http.postForEntity("/api/auth/verify-email",Map.of("token",verification),Map.class).getStatusCode());assertTrue(users.findByEmail(email).orElseThrow().emailVerified);
  assertEquals(HttpStatus.BAD_REQUEST,http.postForEntity("/api/auth/verify-email",Map.of("token",verification),Map.class).getStatusCode());
  assertEquals(HttpStatus.ACCEPTED,http.postForEntity("/api/auth/password/forgot",Map.of("email",email),Map.class).getStatusCode());
  String reset=decryptOutbox(jdbc.queryForObject("select body from email_outbox where recipient=? order by id desc limit 1",String.class,email)).split("token=")[1].split("\\s")[0];
  String next="Reset-"+UUID.randomUUID().toString().replace("-","")+"Aa1!";
  assertEquals(HttpStatus.OK,http.postForEntity("/api/auth/password/reset",Map.of("token",reset,"password",next),Map.class).getStatusCode());
  assertTrue(refreshSessions.findAll().stream().filter(s->s.userId.equals(userId)).allMatch(s->s.revoked));
  assertEquals(HttpStatus.BAD_REQUEST,http.postForEntity("/api/auth/password/reset",Map.of("token",reset,"password",next),Map.class).getStatusCode());
  assertEquals(HttpStatus.UNAUTHORIZED,http.postForEntity("/api/auth/login",Map.of("email",email,"password",TEST_FARMER_PASSWORD),Map.class).getStatusCode());
  assertEquals(HttpStatus.OK,http.postForEntity("/api/auth/login",Map.of("email",email,"password",next),Map.class).getStatusCode());assertNotNull(registration.get("refreshToken"));
 }
 @Test void knowledgeDocumentMustBeApprovedBeforeLexicalRetrieval(){
  String suffix=UUID.randomUUID().toString();AppUser admin=new AppUser();admin.email="kb-admin-"+suffix+"@example.test";admin.fullName="KB Admin";admin.role=com.vetassist.entity.UserRole.ADMIN;admin.passwordHash=passwords.encode(TEST_FARMER_PASSWORD);users.saveAndFlush(admin);
  byte[] pdf;try(var document=new org.apache.pdfbox.pdmodel.PDDocument();var bytes=new java.io.ByteArrayOutputStream()){var page=new org.apache.pdfbox.pdmodel.PDPage();document.addPage(page);try(var stream=new org.apache.pdfbox.pdmodel.PDPageContentStream(document,page)){stream.beginText();stream.setFont(new org.apache.pdfbox.pdmodel.font.PDType1Font(org.apache.pdfbox.pdmodel.font.Standard14Fonts.FontName.HELVETICA),12);stream.newLineAtOffset(50,700);stream.showText("Veterinary guide for calf diarrhea. Keep the calf hydrated and isolate it while contacting a veterinarian for examination and diagnosis.");stream.endText();}document.save(bytes);pdf=bytes.toByteArray();}catch(Exception e){throw new AssertionError(e);}
  var auth=org.springframework.security.core.context.SecurityContextHolder.getContext();try{auth.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(admin.email,"n/a"));Map<String,Object> pending=knowledgeSourceService.ingest("Calf diarrhea guide","Cow","calf diarrhea hydration","https://example.test/guide.pdf","guide.pdf","application/pdf",pdf);assertEquals("PENDING",pending.get("status"));assertFalse(knowledgeChunks.findAll().isEmpty());var request=new AssessmentRequest("Cow","Calf",null,1.0,"FEMALE",List.of("diarrhea"),"calf diarrhea","ONE_TO_3_DAYS",null,null,true,true,null,false,false,"en");assertTrue(knowledgeRetrieval.retrieve(request).stream().noneMatch(x->x.get("title").equals("Calf diarrhea guide")));
   AppUser vet=new AppUser();vet.email="kb-vet-"+suffix+"@example.test";vet.fullName="Verified Reviewer";vet.professionalLicense="SYNTHETIC-REVIEWER";vet.role=com.vetassist.entity.UserRole.VETERINARIAN;vet.verificationStatus="VERIFIED";vet.passwordHash=passwords.encode(TEST_VET_PASSWORD);users.saveAndFlush(vet);auth.setAuthentication(new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(vet.email,"n/a"));knowledgeSourceService.review(((Number)pending.get("id")).longValue(),true,"Reviewed for accuracy and source permission");assertEquals("APPROVED",knowledgeSources.findById(((Number)pending.get("id")).longValue()).orElseThrow().status);assertTrue(knowledgeRetrieval.retrieve(request).stream().anyMatch(x->x.get("title").equals("Calf diarrhea guide")));
  }finally{org.springframework.security.core.context.SecurityContextHolder.clearContext();}
 }
 private String decryptOutbox(String value){try{byte[] key=java.security.MessageDigest.getInstance("SHA-256").digest(jwtSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8));byte[] packed=java.util.Base64.getDecoder().decode(value.substring(7));byte[] iv=java.util.Arrays.copyOfRange(packed,0,12),encrypted=java.util.Arrays.copyOfRange(packed,12,packed.length);var cipher=javax.crypto.Cipher.getInstance("AES/GCM/NoPadding");cipher.init(javax.crypto.Cipher.DECRYPT_MODE,new javax.crypto.spec.SecretKeySpec(key,"AES"),new javax.crypto.spec.GCMParameterSpec(128,iv));return new String(cipher.doFinal(encrypted),java.nio.charset.StandardCharsets.UTF_8);}catch(Exception e){throw new AssertionError(e);}}
 @Test void concurrentRefreshRotationHasExactlyOneWinner() throws Exception {
  String email="parallel-refresh-"+UUID.randomUUID()+"@example.test";String token=(String)register(email).get("refreshToken");
  java.util.concurrent.ExecutorService pool=java.util.concurrent.Executors.newFixedThreadPool(2);
  try {var a=pool.submit(()->http.postForEntity("/api/auth/refresh",Map.of("refreshToken",token),Map.class).getStatusCode());var b=pool.submit(()->http.postForEntity("/api/auth/refresh",Map.of("refreshToken",token),Map.class).getStatusCode());var statuses=List.of(a.get(),b.get());assertEquals(1,statuses.stream().filter(HttpStatus.OK::equals).count());assertEquals(1,statuses.stream().filter(HttpStatus.UNAUTHORIZED::equals).count());}
  finally {pool.shutdownNow();}
 }
 private String refreshHash(String token) { try {return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(token.getBytes(java.nio.charset.StandardCharsets.UTF_8)));} catch(Exception e) {throw new AssertionError(e);} }
 @Test void veterinarianCredentialSubmissionIsPersistedAndAdminEndpointsAreRestricted() {
  String suffix=UUID.randomUUID().toString();
  Map vet=http.postForObject("/api/auth/register/veterinarian",Map.of("fullName","Doctor","email","credential-"+suffix+"@example.test","password",TEST_VET_PASSWORD),Map.class);
  HttpHeaders auth=new HttpHeaders();auth.setBearerAuth((String)vet.get("accessToken"));
  ResponseEntity<Map> before=http.exchange("/api/veterinarian/verification",HttpMethod.GET,new HttpEntity<>(auth),Map.class);
  assertEquals("PENDING",before.getBody().get("verificationStatus"));
  HttpHeaders multipart=new HttpHeaders();multipart.setBearerAuth((String)vet.get("accessToken"));multipart.setContentType(MediaType.MULTIPART_FORM_DATA);
  LinkedMultiValueMap<String,Object> body=new LinkedMultiValueMap<>();body.add("license","LIC-"+suffix);body.add("practiceAddress","Test District, Andhra Pradesh");
  ByteArrayResource pdf=new ByteArrayResource("%PDF-1.4 test credential".getBytes()){public String getFilename(){return "license.pdf";}};
  HttpHeaders fileHeaders=new HttpHeaders();fileHeaders.setContentType(MediaType.APPLICATION_PDF);body.add("file",new HttpEntity<>(pdf,fileHeaders));
  ResponseEntity<Map> submitted=http.exchange("/api/veterinarian/credentials",HttpMethod.POST,new HttpEntity<>(body,multipart),Map.class);
  assertEquals(HttpStatus.OK,submitted.getStatusCode());assertEquals("PENDING",submitted.getBody().get("verificationStatus"));
  ResponseEntity<String> forbidden=http.exchange("/api/admin/veterinarians",HttpMethod.GET,new HttpEntity<>(auth),String.class);
  assertEquals(HttpStatus.FORBIDDEN,forbidden.getStatusCode());
 }
 @Test void approvedVetCanAcceptConsultationAndExchangePersistentMessages() {
  String suffix=UUID.randomUUID().toString();Map farmer=register("consult-farmer-"+suffix+"@example.test");
  Map vet=http.postForObject("/api/auth/register/veterinarian",Map.of("fullName","Consult Vet","email","consult-vet-"+suffix+"@example.test","password",TEST_VET_PASSWORD),Map.class);
  HttpHeaders earlyFarmerHeaders=new HttpHeaders();earlyFarmerHeaders.setBearerAuth((String)farmer.get("accessToken"));earlyFarmerHeaders.setContentType(MediaType.APPLICATION_JSON);Map earlyRequest=http.postForObject("/api/consultations",new HttpEntity<>(Map.of("subject","Verify before assign","details","Credential gating test"),earlyFarmerHeaders),Map.class);HttpHeaders unverifiedHeaders=new HttpHeaders();unverifiedHeaders.setBearerAuth((String)vet.get("accessToken"));ResponseEntity<String> unverifiedAccept=http.exchange("/api/consultations/"+earlyRequest.get("id")+"/accept",HttpMethod.POST,new HttpEntity<>(unverifiedHeaders),String.class);assertEquals(HttpStatus.FORBIDDEN,unverifiedAccept.getStatusCode());
  HttpHeaders vh=new HttpHeaders();vh.setBearerAuth((String)vet.get("accessToken"));vh.setContentType(MediaType.MULTIPART_FORM_DATA);
  LinkedMultiValueMap<String,Object> upload=new LinkedMultiValueMap<>();upload.add("license","LIC-"+suffix);upload.add("practiceAddress","Review District");ByteArrayResource doc=new ByteArrayResource("%PDF-1.4".getBytes()){public String getFilename(){return "credential.pdf";}};HttpHeaders fh=new HttpHeaders();fh.setContentType(MediaType.APPLICATION_PDF);upload.add("file",new HttpEntity<>(doc,fh));
  Map submitted=http.exchange("/api/veterinarian/credentials",HttpMethod.POST,new HttpEntity<>(upload,vh),Map.class).getBody();Long vetId=((Number)submitted.get("id")).longValue();vh.setContentType(MediaType.APPLICATION_JSON);
  String adminEmail="review-"+suffix+"@example.test";AppUser admin=new AppUser();admin.fullName="Admin Reviewer";admin.email=adminEmail;admin.passwordHash=passwords.encode("StrongAdminPass2026");admin.role=com.vetassist.entity.UserRole.ADMIN;users.save(admin);
  Map adminSession=http.postForObject("/api/auth/login",Map.of("email",adminEmail,"password","StrongAdminPass2026"),Map.class);HttpHeaders ah=new HttpHeaders();ah.setBearerAuth((String)adminSession.get("accessToken"));ah.setContentType(MediaType.APPLICATION_JSON);
   Map review=http.exchange("/api/admin/veterinarians/"+vetId+"/decision",HttpMethod.POST,new HttpEntity<>(Map.of("approve",true,"note","License checked"),ah),Map.class).getBody();assertEquals("VERIFIED",review.get("verificationStatus"));ResponseEntity<Map> analytics=http.exchange("/api/admin/analytics",HttpMethod.GET,new HttpEntity<>(ah),Map.class);assertTrue(((Number)analytics.getBody().get("veterinarians")).longValue()>=1);ResponseEntity<List> auditLog=http.exchange("/api/admin/audit-log",HttpMethod.GET,new HttpEntity<>(ah),List.class);assertTrue(auditLog.getBody().stream().anyMatch(x->"VETERINARIAN_VERIFIED".equals(((Map)x).get("action"))));Map profile=http.exchange("/api/vets/profile",HttpMethod.PUT,new HttpEntity<>(Map.of("phone","+911234567890","clinicName","Consultation Clinic","practiceAddress","Review District","contactSharingConsented",true,"latitude",17.385,"longitude",78.4867),vh),Map.class).getBody();assertEquals(true,profile.get("contactSharingConsented"));ResponseEntity<List> nearby=http.getForEntity("/api/vets/nearby?lat=17.38&lng=78.48&radiusKm=5",List.class);assertEquals(1,nearby.getBody().size());assertEquals("STRAIGHT_LINE",((Map)nearby.getBody().get(0)).get("distanceType"));
  ResponseEntity<Map> availability=http.exchange("/api/consultations/availability",HttpMethod.GET,new HttpEntity<>(vh),Map.class);assertEquals(true,availability.getBody().get("availableForConsultations"));Map off=http.exchange("/api/consultations/availability",HttpMethod.PUT,new HttpEntity<>(Map.of("availableForConsultations",false),vh),Map.class).getBody();assertEquals(false,off.get("availableForConsultations"));Map on=http.exchange("/api/consultations/availability",HttpMethod.PUT,new HttpEntity<>(Map.of("availableForConsultations",true),vh),Map.class).getBody();assertEquals(true,on.get("availableForConsultations"));
  String excerpt="Veterinary guidance: monitor appetite, water intake, manure, breathing, and activity. Record when changes began and contact a qualified veterinarian for persistent or worsening signs. This information supports observation and does not diagnose or prescribe.";
  Map source=http.postForObject("/api/admin/knowledge-sources",new HttpEntity<>(Map.of("title","Cow appetite monitoring","species","Cow","topicTags","appetite feeding","sourceUrl","https://vet.example.test/guidance","content",excerpt),ah),Map.class);Long sourceId=((Number)source.get("id")).longValue();
  ResponseEntity<List> queue=http.exchange("/api/veterinarian/knowledge-sources/pending",HttpMethod.GET,new HttpEntity<>(vh),List.class);assertEquals(1,queue.getBody().size());
  Map approved=http.exchange("/api/veterinarian/knowledge-sources/"+sourceId+"/review",HttpMethod.POST,new HttpEntity<>(Map.of("approve",true,"note","Reviewed by credentialed veterinarian"),vh),Map.class).getBody();assertEquals("APPROVED",approved.get("status"));assertTrue(knowledgeSources.findById(sourceId).isPresent());
  AssessmentRequest knowledgeQuery=new AssessmentRequest("Cow",null,null,null,null,List.of("reduced appetite"),"eating less","ONE_TO_3_DAYS",null,null,true,true,null,false,false,"en");assertFalse(knowledgeRetrieval.retrieve(knowledgeQuery).isEmpty());
  HttpHeaders farmerHeaders=new HttpHeaders();farmerHeaders.setBearerAuth((String)farmer.get("accessToken"));farmerHeaders.setContentType(MediaType.APPLICATION_JSON);
  Map animal=http.postForObject("/api/animals",new HttpEntity<>(Map.of("name","Maya","animalType","Cow"),farmerHeaders),Map.class);Long animalId=((Number)animal.get("id")).longValue();
  Map consultation=http.postForObject("/api/consultations",new HttpEntity<>(Map.of("subject","Calf appetite","details","Eating less since yesterday","animalId",animalId),farmerHeaders),Map.class);Long id=((Number)consultation.get("id")).longValue();
  Map accepted=http.exchange("/api/consultations/"+id+"/accept",HttpMethod.POST,new HttpEntity<>(vh),Map.class).getBody();assertEquals("ACCEPTED",accepted.get("status"));
  Map secondFarmer=register("other-farmer-"+suffix+"@example.test");HttpHeaders otherFarmerHeaders=new HttpHeaders();otherFarmerHeaders.setBearerAuth((String)secondFarmer.get("accessToken"));ResponseEntity<String> otherFarmerMessages=http.exchange("/api/consultations/"+id+"/messages",HttpMethod.GET,new HttpEntity<>(otherFarmerHeaders),String.class);assertEquals(HttpStatus.NOT_FOUND,otherFarmerMessages.getStatusCode());Map secondVet=http.postForObject("/api/auth/register/veterinarian",Map.of("fullName","Other Vet","email","other-vet-"+suffix+"@example.test","password",TEST_VET_PASSWORD),Map.class);HttpHeaders otherVetHeaders=new HttpHeaders();otherVetHeaders.setBearerAuth((String)secondVet.get("accessToken"));ResponseEntity<String> otherVetMessages=http.exchange("/api/consultations/"+id+"/messages",HttpMethod.GET,new HttpEntity<>(otherVetHeaders),String.class);assertEquals(HttpStatus.NOT_FOUND,otherVetMessages.getStatusCode());ResponseEntity<String> otherVetAccept=http.exchange("/api/consultations/"+id+"/accept",HttpMethod.POST,new HttpEntity<>(otherVetHeaders),String.class);assertEquals(HttpStatus.FORBIDDEN,otherVetAccept.getStatusCode());
  Map item=Map.of("medicineName","Veterinarian-selected treatment","doseInstruction","As directed after examination","route","Oral","frequency","As directed","duration","As directed","milkWithdrawalDays",0,"meatWithdrawalDays",0);
  Map prescription=http.postForObject("/api/consultations/"+id+"/prescriptions",new HttpEntity<>(Map.of("notes","Recheck if signs worsen","items",List.of(item)),vh),Map.class);Long prescriptionId=((Number)prescription.get("id")).longValue();assertNotNull(prescriptionId);Map savedItem=(Map)((List)prescription.get("items")).get(0);assertEquals(item.get("milkWithdrawalDays"),savedItem.get("milkWithdrawalDays"));assertEquals(item.get("meatWithdrawalDays"),savedItem.get("meatWithdrawalDays"));
  ResponseEntity<byte[]> prescriptionPdf=http.exchange("/api/consultations/"+id+"/prescriptions/"+prescriptionId+"/pdf",HttpMethod.GET,new HttpEntity<>(farmerHeaders),byte[].class);assertEquals(MediaType.APPLICATION_PDF,prescriptionPdf.getHeaders().getContentType());assertTrue(new String(prescriptionPdf.getBody()).startsWith("%PDF"));
  ResponseEntity<List> timeline=http.exchange("/api/animals/"+animalId+"/medical-history",HttpMethod.GET,new HttpEntity<>(farmerHeaders),List.class);assertEquals(2,timeline.getBody().size());assertTrue(timeline.getBody().stream().anyMatch(x->"PRESCRIPTION".equals(((Map)x).get("type"))));assertTrue(timeline.getBody().stream().anyMatch(x->"CONSULTATION".equals(((Map)x).get("type"))));
  ResponseEntity<String> farmerIssue=http.postForEntity("/api/consultations/"+id+"/prescriptions",new HttpEntity<>(Map.of("notes","unauthorized","items",List.of(item)),farmerHeaders),String.class);assertEquals(HttpStatus.FORBIDDEN,farmerIssue.getStatusCode());
  http.exchange("/api/consultations/"+id+"/messages",HttpMethod.POST,new HttpEntity<>(Map.of("body","Please share temperature."),farmerHeaders),Map.class);
  ResponseEntity<List> chat=http.exchange("/api/consultations/"+id+"/messages",HttpMethod.GET,new HttpEntity<>(vh),List.class);assertEquals(1,chat.getBody().size());
  ResponseEntity<String> disabledCallStart=http.exchange("/api/consultations/"+id+"/calls",HttpMethod.POST,new HttpEntity<>(Map.of(),farmerHeaders),String.class);assertEquals(HttpStatus.NOT_FOUND,disabledCallStart.getStatusCode());ResponseEntity<String> disabledCallSignals=http.exchange("/api/consultations/"+id+"/calls/1/signals",HttpMethod.GET,new HttpEntity<>(vh),String.class);assertEquals(HttpStatus.NOT_FOUND,disabledCallSignals.getStatusCode());
  Map completed=http.exchange("/api/consultations/"+id+"/complete",HttpMethod.POST,new HttpEntity<>(farmerHeaders),Map.class).getBody();assertEquals("COMPLETED",completed.get("status"));
  Map emergencyAssessment=http.postForObject("/api/health-assessments",new HttpEntity<>(Map.of("animalType","Cow","symptoms",List.of("Difficulty breathing"),"description","Labored breathing","duration","LESS_THAN_6_HOURS","standingNormally",true,"breathingNormal",false,"language","en"),farmerHeaders),Map.class);Long eventId=((Number)emergencyAssessment.get("emergencyEventId")).longValue();
  Map escalated=http.postForObject("/api/emergency-events/"+eventId+"/escalate",new HttpEntity<>(null,farmerHeaders),Map.class);assertEquals("REQUESTED",escalated.get("status"));Long emergencyConsultationId=((Number)escalated.get("consultationId")).longValue();
  ResponseEntity<List> urgentQueue=http.exchange("/api/consultations/available",HttpMethod.GET,new HttpEntity<>(vh),List.class);Map urgent=(Map)urgentQueue.getBody().get(0);assertEquals(true,urgent.get("emergency"));
  http.exchange("/api/consultations/"+emergencyConsultationId+"/accept",HttpMethod.POST,new HttpEntity<>(vh),Map.class);
  ResponseEntity<List> acceptedEvents=http.exchange("/api/emergency-events",HttpMethod.GET,new HttpEntity<>(farmerHeaders),List.class);assertEquals("ACCEPTED",((Map)acceptedEvents.getBody().get(0)).get("status"));
  http.exchange("/api/consultations/"+emergencyConsultationId+"/complete",HttpMethod.POST,new HttpEntity<>(vh),Map.class);
  ResponseEntity<List> completedEvents=http.exchange("/api/emergency-events",HttpMethod.GET,new HttpEntity<>(farmerHeaders),List.class);assertEquals("COMPLETED",((Map)completedEvents.getBody().get(0)).get("status"));
 }
 @Test void optionalImageAssessmentPersistsAndEmergencyDetectorRemainsIndependent() throws Exception {
  String suffix=UUID.randomUUID().toString();Map farmer=register("image-farmer-"+suffix+"@example.test");HttpHeaders auth=new HttpHeaders();auth.setBearerAuth((String)farmer.get("accessToken"));auth.setContentType(MediaType.MULTIPART_FORM_DATA);
  LinkedMultiValueMap<String,Object> form=new LinkedMultiValueMap<>();String json="{\"animalType\":\"Cow\",\"animalName\":\"Maya\",\"symptoms\":[\"Difficulty breathing\"],\"description\":\"Labored breathing\",\"duration\":\"LESS_THAN_6_HOURS\",\"standingNormally\":true,\"breathingNormal\":false,\"language\":\"en\"}";HttpHeaders jsonHeaders=new HttpHeaders();jsonHeaders.setContentType(MediaType.APPLICATION_JSON);form.add("assessment",new HttpEntity<>(json,jsonHeaders));byte[] png={(byte)137,80,78,71,13,10,26,10};ByteArrayResource image=new ByteArrayResource(png){public String getFilename(){return "symptom.png";}};HttpHeaders imageHeaders=new HttpHeaders();imageHeaders.setContentType(MediaType.IMAGE_PNG);form.add("image",new HttpEntity<>(image,imageHeaders));
  Map response=http.exchange("/api/health-assessments/with-image",HttpMethod.POST,new HttpEntity<>(form,auth),Map.class).getBody();Long id=((Number)response.get("id")).longValue();assertEquals(true,response.get("emergency"));assertNotNull(response.get("emergencyEventId"));var saved=assessments.findById(id).orElseThrow();assertEquals("en",saved.language);assertEquals(8,saved.imageData.length);assertEquals("image/png",saved.imageContentType);
 }
 private Map<String,Object> register(String email){Map<String,Object> request=Map.of("fullName","Integration Farmer","email",email,"password",TEST_FARMER_PASSWORD);return http.postForObject("/api/auth/register/farmer",request,Map.class);}
 @Test void farmerCannotReadOrChangeVeterinarianProfileAndUnconsentedDoctorIsHidden(){String suffix=UUID.randomUUID().toString();Map<String,Object> farmer=register("profile-farmer-"+suffix+"@example.test");HttpHeaders headers=new HttpHeaders();headers.setBearerAuth((String)farmer.get("accessToken"));ResponseEntity<String> forbidden=http.exchange("/api/vets/profile",HttpMethod.GET,new HttpEntity<>(headers),String.class);assertEquals(HttpStatus.FORBIDDEN,forbidden.getStatusCode());AppUser vet=user("private-vet-"+suffix,com.vetassist.entity.UserRole.VETERINARIAN,"Private Clinic Vet");vet.active=true;vet.verificationStatus="VERIFIED";vet.phone="+911234567890";vet.practiceAddress="Private Clinic";vet.clinicLatitude=17.385;vet.clinicLongitude=78.4867;users.save(vet);ResponseEntity<List> nearby=http.getForEntity("/api/vets/nearby?lat=17.385&lng=78.4867&radiusKm=5",List.class);assertTrue(nearby.getBody().stream().noneMatch(x->"Private Clinic Vet".equals(((Map)x).get("name"))));}
 @Test void concurrentVeterinarianAcceptanceIsAtomic(){String suffix=UUID.randomUUID().toString();AppUser farmer=user("atomic-farmer-"+suffix,com.vetassist.entity.UserRole.FARMER,"Farmer");AppUser first=user("atomic-vet1-"+suffix,com.vetassist.entity.UserRole.VETERINARIAN,"Vet One");AppUser second=user("atomic-vet2-"+suffix,com.vetassist.entity.UserRole.VETERINARIAN,"Vet Two");Consultation c=new Consultation();c.farmer=farmer;c.subject="Concurrent acceptance";c.details="race safety";c=consultationRepository.save(c);Long id=c.id;var tx=new org.springframework.transaction.support.TransactionTemplate(transactionManager);java.util.concurrent.ExecutorService pool=java.util.concurrent.Executors.newFixedThreadPool(2);try{var one=pool.submit(()->tx.execute(status->consultationRepository.acceptIfRequested(id,first,java.time.Instant.now())));var two=pool.submit(()->tx.execute(status->consultationRepository.acceptIfRequested(id,second,java.time.Instant.now())));int won=one.get()+two.get();assertEquals(1,won);Consultation stored=consultationRepository.findById(id).orElseThrow();assertEquals("ACCEPTED",stored.status);assertTrue(stored.veterinarian.id.equals(first.id)||stored.veterinarian.id.equals(second.id));}catch(Exception e){throw new AssertionError("Concurrent acceptance test failed",e);}finally{pool.shutdownNow();}}
 private AppUser user(String email,com.vetassist.entity.UserRole role,String name){AppUser u=new AppUser();u.email=email+"@example.test";u.fullName=name;u.passwordHash=passwords.encode(TEST_FARMER_PASSWORD);u.role=role;u.verificationStatus=role==com.vetassist.entity.UserRole.VETERINARIAN?"VERIFIED":"NOT_REQUIRED";return users.save(u);}
}
