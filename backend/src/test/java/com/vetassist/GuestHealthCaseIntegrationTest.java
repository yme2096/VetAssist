package com.vetassist;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "vetassist.auth.rate-limit=1000")
class GuestHealthCaseIntegrationTest {
    @Autowired TestRestTemplate http;
    private final String password = "Guest-" + UUID.randomUUID().toString().replace("-", "") + "Aa1!";

    @Test void farmerConversationEscalatesInabilityToStandAndAcknowledgesDeathReport() {
        Map created=http.postForObject("/api/guest/health-cases",Map.of("assessment",
            assessment("Cow",List.of(),"my cow is not eating grass","en"),"allowAiProcessing",false),Map.class);
        assertEquals(false,created.get("emergency"));
        Map farmer=http.postForObject("/api/auth/register/farmer",Map.of("fullName","Synthetic Farmer",
            "email","conversation-"+UUID.randomUUID()+"@example.test","password",password),Map.class);
        HttpHeaders headers=new HttpHeaders(); headers.setBearerAuth((String)farmer.get("accessToken"));
        headers.set("X-Guest-Session",created.get("sessionToken").toString()); headers.setContentType(MediaType.APPLICATION_JSON);
        Map animal=http.exchange("/api/animals",HttpMethod.POST,new HttpEntity<>(Map.of("name","Synthetic cow","animalType","Cow"),headers),Map.class).getBody();
        Map claim=http.exchange("/api/guest/health-cases/"+created.get("id")+"/claim?animalId="+animal.get("id"),HttpMethod.POST,new HttpEntity<>(null,headers),Map.class).getBody();
        String path="/api/health-assessments/"+claim.get("assessmentId");
        List<String> turns=List.of("what i need to do","it is not at all eatign just sleeping not drinking also not standing also",
            "does not eating at all","what to do","it is died");
        for(int i=0;i<turns.size();i++){
            var response=http.exchange(path+"/messages",HttpMethod.POST,new HttpEntity<>(Map.of("message",turns.get(i),"allowAiProcessing",false),headers),Map.class);
            assertEquals(HttpStatus.OK,response.getStatusCode());
            Map result=(Map)response.getBody().get("result");
            List<Map> messages=(List<Map>)response.getBody().get("messages");
            String reply=messages.getLast().get("body").toString();
            assertEquals(i>0,response.getBody().get("emergency"));
            if(i==0) assertTrue(reply.contains("Contact a veterinarian promptly"),reply);
            if(i>0){
                assertEquals("EMERGENCY",result.get("riskLevel"));
                assertTrue(((List)result.get("triggerKeys")).contains("STANDING"),result.toString());
                assertEquals("AWAITING_VETERINARIAN",result.get("caseStatus"));
            }
            if(i==4){
                assertEquals(true,result.get("reportedDeath"));
                assertTrue(reply.contains("I'm very sorry") && reply.contains("cannot confirm death"),reply);
                assertEquals(List.of(),result.get("followUpQuestions"));
            }
        }
        Map reopened=http.exchange(path,HttpMethod.GET,new HttpEntity<>(headers),Map.class).getBody();
        Map result=(Map)reopened.get("result");
        assertEquals(true,reopened.get("emergency"));
        assertEquals(true,result.get("reportedDeath"));
        assertTrue(result.get("observationsToTellVeterinarian").toString().contains("not drinking also not standing"));
        assertEquals(11,((List)result.get("conversationMessages")).size());
    }

    @Test void emergencyCaseAndFollowupAreAvailableWithoutAuthenticationAndSessionIsRequired() {
        Map<String, Object> assessment = assessment("Cow", List.of("Swelling"), "The cow has a bloated, distended stomach", "en");
        ResponseEntity<Map> created = http.postForEntity("/api/guest/health-cases",
                Map.of("assessment", assessment, "allowAiProcessing", true), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertEquals(true, created.getBody().get("emergency"));
        assertEquals("EMERGENCY_RULES", ((Map) created.getBody().get("result")).get("serviceMode"));
        assertTrue(((List<?>) ((Map) created.getBody().get("result")).get("triggeredObservations")).toString().contains("bloat"));
        String id = created.getBody().get("id").toString(); String token = created.getBody().get("sessionToken").toString();
        assertEquals(43, token.length());
        assertEquals(HttpStatus.FORBIDDEN, http.getForEntity("/api/guest/health-cases/" + id, Map.class).getStatusCode());
        HttpHeaders guest = new HttpHeaders(); guest.set("X-Guest-Session", token); guest.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> followup = http.exchange("/api/guest/health-cases/" + id + "/messages", HttpMethod.POST,
                new HttpEntity<>(Map.of("message", "The animal is now struggling to breathe"), guest), Map.class);
        assertEquals(HttpStatus.OK, followup.getStatusCode());
        assertEquals(true, followup.getBody().get("emergency"));
        assertFalse(((List<?>) ((Map) followup.getBody().get("result")).get("triggeredObservations")).isEmpty());
    }

    @Test void reportedBloatFeverAndNoNearbyVetGetsContextualFollowup() {
        String text="Its stomach has been bloated since last night and it has fever. What first aid should I provide? There is no veterinarian near me now.";
        Map created=http.postForObject("/api/guest/health-cases",Map.of("assessment",assessment("Cow",List.of(),text,"en")),Map.class);
        assertEquals(true,created.get("emergency"));
        Map result=(Map)created.get("result");
        assertTrue(result.get("additionalObservations").toString().contains("Fever"));
        HttpHeaders headers=new HttpHeaders();headers.set("X-Guest-Session",created.get("sessionToken").toString());
        var response=http.exchange("/api/guest/health-cases/"+created.get("id")+"/messages",HttpMethod.POST,
            new HttpEntity<>(Map.of("message","The swelling is increasing and she is breathing harder"),headers),Map.class);
        assertEquals(HttpStatus.OK,response.getStatusCode());
        var messages=(List<Map>)response.getBody().get("messages");
        String reply=messages.getLast().get("body").toString();
        assertTrue(reply.contains("swelling is increasing"));assertTrue(reply.contains("reported fever"));
        assertTrue(reply.contains("government veterinary hospital"));
    }

    @Test void emergencyConversationKeepsSignsAndRoutesQuestionsInBothLanguages() {
        var scenarios=List.of(
            List.of("en","My cow stomach is bloated","It is not taking breath","What should I do?",
                "What if the doctor is unavailable?","What precautions should I take?"),
            List.of("te","నా ఆవు పొట్ట ఉబ్బింది","అది ఊపిరి తీసుకోవడం లేదు","నేను ఏమి చేయాలి?",
                "పశువైద్యుడు అందుబాటులో లేకపోతే ఏమి చేయాలి?","ఏ జాగ్రత్తలు తీసుకోవాలి?"));
        for(var scenario:scenarios) {
            String language=scenario.getFirst();
            Map created=http.postForObject("/api/guest/health-cases",
                Map.of("assessment",assessment("Cow",List.of(),scenario.get(1),language)),Map.class);
            assertEquals(true,created.get("emergency"));
            String path="/api/guest/health-cases/"+created.get("id");
            HttpHeaders headers=new HttpHeaders();headers.set("X-Guest-Session",created.get("sessionToken").toString());
            String[] intents={"OBSERVATION","ACTION","NO_VET","PRECAUTIONS"};
            Map latest=created;
            for(int i=0;i<intents.length;i++) {
                var response=http.exchange(path+"/messages",HttpMethod.POST,
                    new HttpEntity<>(Map.of("message",scenario.get(i+2)),headers),Map.class);
                assertEquals(HttpStatus.OK,response.getStatusCode());
                latest=response.getBody();assertEquals(true,latest.get("emergency"));
                Map result=(Map)latest.get("result");
                assertEquals(intents[i],result.get("conversationIntent"));
                assertTrue(((List)result.get("triggerKeys")).contains("BLOAT"));
                assertTrue(((List)result.get("triggerKeys")).contains("BREATHING"));
                assertEquals("EMERGENCY_RULES",result.get("serviceMode"));
            }
            Map reopened=http.exchange(path,HttpMethod.GET,new HttpEntity<>(headers),Map.class).getBody();
            assertEquals(latest.get("messages"),reopened.get("messages"));
            assertEquals(9,((List)reopened.get("messages")).size());
            Map assessment=(Map)reopened.get("assessment");
            String description=Objects.toString(assessment.get("description"),"");
            assertFalse(description.contains(scenario.get(3)));
            var noConsent=http.exchange(path+"/emergency-questions",HttpMethod.POST,
                new HttpEntity<>(null,headers),Map.class);
            assertEquals("AI_CONSENT_REQUIRED",noConsent.getBody().get("serviceMode"));
            assertEquals(HttpStatus.FORBIDDEN,http.postForEntity(path+"/emergency-questions",null,Map.class).getStatusCode());
            assertEquals(HttpStatus.OK,http.exchange(path+"/reviewed-precautions",HttpMethod.GET,
                new HttpEntity<>(headers),Map.class).getStatusCode());
        }
    }

    @Test void newEmergencyOverridesOrdinaryGateAndExtendsCaseExpiry() {
        Map created = http.postForObject("/api/guest/health-cases",
                Map.of("assessment",assessment("Cow",List.of(),"ఆకలి తగ్గింది","te")),Map.class);
        String path = "/api/guest/health-cases/" + created.get("id");
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-Guest-Session",created.get("sessionToken").toString());
        var update=http.exchange(path + "/messages",HttpMethod.POST,
                new HttpEntity<>(Map.of("message","ఇప్పుడు కడుపు బాగా ఉబ్బింది"),headers), Map.class);
        assertEquals(HttpStatus.OK,update.getStatusCode());
        assertEquals(true,update.getBody().get("emergency"));
        assertEquals(false,update.getBody().get("registrationRequired"));
        assertTrue(java.time.Instant.parse(update.getBody().get("expiresAt").toString())
                .isAfter(java.time.Instant.now().plus(6,java.time.temporal.ChronoUnit.DAYS)));
        assertTrue(((Map)update.getBody().get("result")).get("summary").toString().contains("పొట్ట"));
        assertEquals(HttpStatus.OK,http.exchange(path + "/reviewed-precautions",HttpMethod.GET,
                new HttpEntity<>(headers), Map.class).getStatusCode());
    }

    @Test void ordinaryGuestCaseGatesFollowupsThenFarmerCanExplicitlySaveIt() {
        ResponseEntity<Map> created = http.postForEntity("/api/guest/health-cases",
                Map.of("assessment", assessment("Cow", List.of("Cough"), "A mild cough began yesterday", "en"), "allowAiProcessing", false), Map.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        String id = created.getBody().get("id").toString(), token = created.getBody().get("sessionToken").toString();
        HttpHeaders guest = new HttpHeaders(); guest.set("X-Guest-Session", token); guest.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> gated = http.exchange("/api/guest/health-cases/" + id + "/messages", HttpMethod.POST,
                new HttpEntity<>(Map.of("message", "It is eating less today"), guest), Map.class);
        assertEquals(true, gated.getBody().get("registrationRequired"));

        String email = "guest-" + UUID.randomUUID() + "@example.test";
        Map farmer = http.postForObject("/api/auth/register/farmer", Map.of("fullName", "Guest Farmer", "email", email, "password", password), Map.class);
        HttpHeaders farmerHeaders = new HttpHeaders(); farmerHeaders.setBearerAuth((String)farmer.get("accessToken"));
        farmerHeaders.set("X-Guest-Session", token); farmerHeaders.setContentType(MediaType.APPLICATION_JSON);
        Map animal = http.exchange("/api/animals", HttpMethod.POST,
                new HttpEntity<>(Map.of("name", "Guest Cow", "animalType", "Cow"), farmerHeaders), Map.class).getBody();
        Long animalId = ((Number)animal.get("id")).longValue();
        Map wrongSpecies=http.exchange("/api/animals", HttpMethod.POST,
                new HttpEntity<>(Map.of("name","Guest Goat","animalType","Goat"),farmerHeaders),Map.class).getBody();
        String claimPath="/api/guest/health-cases/" + id + "/claim?animalId=";
        assertEquals(HttpStatus.BAD_REQUEST,http.exchange(claimPath + wrongSpecies.get("id"),
                HttpMethod.POST,new HttpEntity<>(null,farmerHeaders),Map.class).getStatusCode());
        Map otherFarmer=http.postForObject("/api/auth/register/farmer",
                Map.of("fullName","Another Farmer","email","second-"+UUID.randomUUID()+"@example.test","password",password),Map.class);
        HttpHeaders otherHeaders=new HttpHeaders(); otherHeaders.setBearerAuth((String)otherFarmer.get("accessToken"));
        otherHeaders.set("X-Guest-Session",token);
        assertEquals(HttpStatus.NOT_FOUND,http.exchange(claimPath+animalId,
                HttpMethod.POST,new HttpEntity<>(null,otherHeaders),Map.class).getStatusCode());
        ResponseEntity<Map> claimed = http.exchange("/api/guest/health-cases/" + id + "/claim?animalId=" + animalId,
                HttpMethod.POST, new HttpEntity<>(null, farmerHeaders), Map.class);
        assertEquals(HttpStatus.OK, claimed.getStatusCode());
        Long assessmentId = ((Number)claimed.getBody().get("assessmentId")).longValue();
        ResponseEntity<Map> retry = http.exchange(claimPath + animalId, HttpMethod.POST,
                new HttpEntity<>(null, farmerHeaders), Map.class);
        assertEquals(HttpStatus.OK, retry.getStatusCode());
        assertEquals(assessmentId, ((Number)retry.getBody().get("assessmentId")).longValue());
        assertEquals(true, retry.getBody().get("alreadyClaimed"));
        assertEquals(HttpStatus.FORBIDDEN, http.exchange(claimPath + animalId, HttpMethod.POST,
                new HttpEntity<>(null, otherHeaders), Map.class).getStatusCode());
        ResponseEntity<Map> saved = http.exchange("/api/health-assessments/" + assessmentId, HttpMethod.GET,
                new HttpEntity<>(farmerHeaders), Map.class);
        assertEquals(HttpStatus.OK, saved.getStatusCode());
        List<Map> transcript = (List<Map>) ((Map) saved.getBody().get("result")).get("conversationMessages");
        assertEquals(1, transcript.size());
        assertTrue(transcript.get(0).get("body").toString().contains("A mild cough began yesterday"));
        ResponseEntity<Map> followup = http.exchange("/api/health-assessments/" + assessmentId + "/messages", HttpMethod.POST,
                new HttpEntity<>(Map.of("message", "The cough is still present today", "allowAiProcessing", false), farmerHeaders), Map.class);
        assertEquals(HttpStatus.OK, followup.getStatusCode());
        ResponseEntity<Map> reopened = http.exchange("/api/health-assessments/" + assessmentId, HttpMethod.GET,
                new HttpEntity<>(farmerHeaders), Map.class);
        List<Map> reopenedTranscript = (List<Map>) ((Map) reopened.getBody().get("result")).get("conversationMessages");
        assertEquals(3, reopenedTranscript.size());
        assertEquals("The cough is still present today", reopenedTranscript.get(1).get("body"));
        ResponseEntity<Map> recovering = http.exchange("/api/health-assessments/" + assessmentId + "/status", HttpMethod.PATCH,
                new HttpEntity<>(Map.of("status", "RECOVERING"), farmerHeaders), Map.class);
        assertEquals(HttpStatus.OK, recovering.getStatusCode());
        assertEquals("RECOVERING", recovering.getBody().get("caseStatus"));
        ResponseEntity<List> timeline = http.exchange("/api/animals/" + animalId + "/medical-history", HttpMethod.GET,
                new HttpEntity<>(farmerHeaders), List.class);
        assertFalse(timeline.getBody().isEmpty());
        assertEquals(HttpStatus.FORBIDDEN, http.exchange("/api/guest/health-cases/" + id, HttpMethod.GET,
                new HttpEntity<>(guest), Map.class).getStatusCode());
    }

    @Test void repeatedGuestSubmissionAndFollowupAreReplayedWithoutDuplicates() {
        byte[] bytes=new byte[32];new java.security.SecureRandom().nextBytes(bytes);
        String key=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        HttpHeaders headers=new HttpHeaders();headers.setContentType(MediaType.APPLICATION_JSON);headers.set("X-Guest-Request-Token",key);
        var payload=Map.of("assessment",assessment("Cow",List.of(),"Synthetic severe abdominal swelling","en"));
        var first=http.exchange("/api/guest/health-cases",HttpMethod.POST,new HttpEntity<>(payload,headers),Map.class);
        var replay=http.exchange("/api/guest/health-cases",HttpMethod.POST,new HttpEntity<>(payload,headers),Map.class);
        assertEquals(first.getBody().get("id"),replay.getBody().get("id"));
        String path="/api/guest/health-cases/"+first.getBody().get("id")+"/messages";
        HttpHeaders follow=new HttpHeaders();follow.set("X-Guest-Session",key);follow.set("X-Submission-Key",UUID.randomUUID().toString());
        var body=new HttpEntity<>(Map.of("message","Synthetic new observation"),follow);
        var a=http.exchange(path,HttpMethod.POST,body,Map.class);
        var b=http.exchange(path,HttpMethod.POST,body,Map.class);
        assertEquals(((List<?>)a.getBody().get("messages")).size(),((List<?>)b.getBody().get("messages")).size());
    }

    @Test void crossOriginGuestMarkerGatesRoutineButNeverEmergency() {
        HttpHeaders headers=new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Guest-Check-Used","1");
        var routine=Map.of("assessment",assessment("Cow",List.of(),"Synthetic cow eating less","en"));
        var urgent=Map.of("assessment",assessment("Cow",List.of(),"Synthetic cow is not breathing","en"));
        assertEquals(HttpStatus.PRECONDITION_REQUIRED,http.exchange("/api/guest/health-cases",HttpMethod.POST,
            new HttpEntity<>(routine,headers),Map.class).getStatusCode());
        assertEquals(HttpStatus.CREATED,http.exchange("/api/guest/health-cases",HttpMethod.POST,
            new HttpEntity<>(urgent,headers),Map.class).getStatusCode());
    }

    private Map<String,Object> assessment(String type, List<String> symptoms, String description, String language) {
        return Map.of("animalType", type, "symptoms", symptoms, "description", description,
                "duration", "LESS_THAN_6_HOURS", "language", language);
    }
}
