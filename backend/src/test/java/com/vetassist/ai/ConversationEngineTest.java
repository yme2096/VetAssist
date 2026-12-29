package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.service.EmergencyDetector;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ConversationEngineTest {
  private AssessmentRequest request(String text,String language) {
    return new AssessmentRequest("Cow","Synthetic cow",null,4.0,null,List.of(),text,"UNKNOWN",
      "UNKNOWN","UNKNOWN",null,null,null,null,null,language,null);
  }
  private Map<String,String> farmer(String text){return Map.of("sender","FARMER","body",text);}
  @Test void deteriorationAndQuestionsRetainFactsAndEscalateIndependently() {
    var r=request("My cow is not eating grass.","en");
    var messages=new ArrayList<Map<String,String>>();
    messages.add(farmer(r.description()));messages.add(farmer("What should I do?"));
    assertEquals("refusing",ConversationEngine.facts(r,messages).get("feeding"));
    assertEquals("ACTION",ConversationEngine.intent("What should I do?"));
    assertFalse(ConversationEngine.respond(r,"What should I do?",messages,false).get("summary").toString().isBlank());
    messages.add(farmer("It is not drinking and cannot stand."));
    var updated=EmergencyContext.withObservation(r,"It is not drinking and cannot stand.");
    assertFalse(new EmergencyDetector().triggeredObservations(updated).isEmpty());
    assertEquals("refusing",ConversationEngine.facts(updated,messages).get("water"));
    assertEquals("unable",ConversationEngine.facts(updated,messages).get("standing"));
    assertEquals("NO_VET",ConversationEngine.intent("No veterinarian is nearby."));
    assertEquals("PRECAUTIONS",ConversationEngine.intent("What precautions should I take?"));
  }
  @Test void recoveryAndDeathDoNotAskRoutineQuestions() {
    var r=request("My cow is eating less but drinking normally.","en");
    var messages=List.of(farmer(r.description()),farmer("It started yesterday."),farmer("Today it is eating normally again."));
    var facts=ConversationEngine.facts(r,messages);
    assertEquals("normal",facts.get("feeding"));assertEquals("normal",facts.get("water"));
    assertEquals("RECOVERY_REPORTED",ConversationEngine.intent("Today it is eating normally again."));
    var result=ConversationEngine.respond(r,"My cow died.",messages,true);
    assertEquals("DEATH_REPORTED",result.get("conversationIntent"));
    assertTrue(((List<?>)result.get("followUpQuestions")).isEmpty());
    assertTrue(result.get("summary").toString().contains("sorry"));
    assertNotEquals("DEATH_REPORTED",ConversationEngine.intent("My cow is not dead"));
  }
  @Test void teluguAndRomanizedObservationsAndIntent() {
    var r=request("నా ఆవు మేత తినడం లేదు","te");
    var messages=List.of(farmer(r.description()),farmer("నీళ్లు తాగడం లేదు"),farmer("అది నిలబడలేకపోతుంది"));
    var facts=ConversationEngine.facts(r,messages);
    assertEquals("refusing",facts.get("feeding"));assertEquals("refusing",facts.get("water"));
    assertEquals("unable",facts.get("standing"));
    assertEquals("ACTION",ConversationEngine.intent("నేను ఏమి చేయాలి?"));
    assertEquals("ACTION",ConversationEngine.intent("ippudu em cheyali"));
    assertEquals("PRECAUTIONS",ConversationEngine.intent("em jagrattalu"));
  }
  @Test void TeluguWordOrderAndReportedChangesArePreserved() {
    var r=request("ఆవు మేత తక్కువగా తింటోంది, నీరు మామూలుగా తాగుతోంది.","te");
    var messages=List.of(farmer(r.description()),farmer("ఈ రోజు మామూలుగా మేత తింటోంది."));
    assertEquals("normal",ConversationEngine.facts(r,messages).get("water"));
    assertEquals("normal",ConversationEngine.facts(r,messages).get("feeding"));
    assertTrue(ConversationEngine.changes(messages).stream().anyMatch(c->
      c.get("field").equals("feeding") && c.get("from").equals("reduced") && c.get("to").equals("normal")));
  }
  private Map<String,Object> compose(RestClient.Builder builder,String language) {
    var r=request("My cow is eating less but drinking normally.",language);
    return ConversationComposer.compose(r,r.description(),List.of(farmer(r.description())),
      List.of(),List.of(),"test","model","https://test.invalid/v1","GROQ_RAG",builder,new ObjectMapper(),0,0);
  }
  @Test void providerPlanIsValidatedAndLocallyRendered() {
    var builder=RestClient.builder();var server=MockRestServiceServer.bindTo(builder).build();
    server.expect(requestTo("https://test.invalid/v1/chat/completions")).andRespond(withSuccess(
      "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{\\\"focusFacts\\\":[\\\"feeding\\\",\\\"water\\\"],\\\"sourceIds\\\":[],\\\"questionIds\\\":[\\\"onset\\\"]}\"}}]}",MediaType.APPLICATION_JSON));
    var result=compose(builder,"te");assertEquals("GROQ_CONTEXT",result.get("serviceMode"));
    assertTrue(result.get("summary").toString().contains("మేత"));server.verify();
  }
  @Test void invalidPlansAndRateLimitsNeverBecomeLiveResponses() {
    for(boolean invalid:List.of(true,false)) {
      var builder=RestClient.builder();var server=MockRestServiceServer.bindTo(builder).build();
      var response=invalid?withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"focusFacts\\\":[\\\"invented\\\"],\\\"sourceIds\\\":[],\\\"questionIds\\\":[]}\"}}]}",MediaType.APPLICATION_JSON)
        :withStatus(HttpStatus.TOO_MANY_REQUESTS);
      server.expect(requestTo("https://test.invalid/v1/chat/completions")).andRespond(response);
      assertEquals("AI_PROVIDER_UNAVAILABLE",compose(builder,"en").get("serviceMode"));server.verify();
    }
  }
}
