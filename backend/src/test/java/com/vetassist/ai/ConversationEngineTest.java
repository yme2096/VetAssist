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
      "{\"choices\":[{\"finish_reason\":\"stop\",\"message\":{\"content\":\"{\\\"focusFacts\\\":[\\\"feeding\\\",\\\"water\\\"],\\\"sourceIds\\\":[],\\\"educationIds\\\":[\\\"diet\\\"],\\\"questionIds\\\":[\\\"onset\\\"]}\"}}]}",MediaType.APPLICATION_JSON));
    var result=compose(builder,"te");assertEquals("GROQ_CONTEXT",result.get("serviceMode"));
    assertTrue(result.get("summary").toString().contains("జీర్ణక్రియ"));
    assertFalse(((List<?>)result.get("educationSources")).isEmpty());server.verify();
  }
  @Test void invalidPlansAndRateLimitsNeverBecomeLiveResponses() {
    for(boolean invalid:List.of(true,false)) {
      var builder=RestClient.builder();var server=MockRestServiceServer.bindTo(builder).build();
      var response=invalid?withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"focusFacts\\\":[\\\"invented\\\"],\\\"sourceIds\\\":[],\\\"educationIds\\\":[\\\"diet\\\"],\\\"questionIds\\\":[]}\"}}]}",MediaType.APPLICATION_JSON)
        :withStatus(HttpStatus.TOO_MANY_REQUESTS);
      server.expect(requestTo("https://test.invalid/v1/chat/completions")).andRespond(response);
      assertEquals("AI_PROVIDER_UNAVAILABLE",compose(builder,"en").get("serviceMode"));server.verify();
    }
  }

  @Test void feedingQuestionHasUsefulCitedExplanationEvenWithoutProvider() {
    var r=request("My cow is eating less but drinking normally.","en");
    var result=ConversationEngine.respond(r,"Why is this happening?",List.of(farmer(r.description())),false);
    assertEquals("CAUSE",result.get("conversationIntent"));
    assertTrue(result.get("summary").toString().contains("sudden change in feed quality"));
    assertTrue(result.get("summary").toString().contains("does not establish the cause"));
    assertTrue(result.get("educationSources").toString().contains("msdvetmanual.com"));
    assertTrue(result.get("followUpQuestions").toString().contains("feed changed"));
    var updated=ConversationEngine.respond(r,"I changed the feed yesterday.",List.of(farmer(r.description()),farmer("I changed the feed yesterday.")),false);
    assertFalse(updated.get("followUpQuestions").toString().contains("feed changed"));
  }
  @Test void educationIsSpeciesSpecificAndNeverAddedToAnEmergency() {
    var r=request("Cow coughing with a fever.","en");
    var result=ConversationEngine.respond(r,r.description(),List.of(),false);
    assertTrue(result.get("summary").toString().contains("respiratory illnesses"));
    assertTrue(((List<?>)result.get("educationSources")).size()==1);
    assertFalse(ConversationEngine.respond(r,"Cannot breathe",List.of(),true).containsKey("educationSources"));
    var goat=new AssessmentRequest("Goat","Synthetic goat",null,null,null,List.of(),"Not eating","UNKNOWN",null,null,null,null,null,null,null,"en",null);
    assertFalse(ConversationEngine.respond(goat,goat.description(),List.of(),false).containsKey("educationSources"));
  }
  @Test void greetingAndThankYouDontPretendToBeSymptoms() {
    var r=request("Hello","en");
    for(String text:List.of("Hello","What can you do?","Thanks!")) {
      var result=ConversationEngine.respond(r,text,List.of(),false);
      assertFalse(result.get("summary").toString().contains("recorded the changes"));
      assertTrue(((List<?>) result.get("followUpQuestions")).isEmpty());
      assertFalse(result.containsKey("educationSources"));
    }
  }
  @Test void providerCanChooseAnExplanationAndUsefulQuestionsButNotInventOne() {
    var r=request("My cow is eating less in very hot weather.","en");
    for(String id:List.of("heat","invented")) {
      var builder=RestClient.builder();var server=MockRestServiceServer.bindTo(builder).build();
      var json=new ObjectMapper();
      try {
        String plan=json.writeValueAsString(Map.of("focusFacts",List.of("feeding"),"sourceIds",List.of(),"educationIds",List.of(id),"questionIds",List.of("feedChange")));
        String response=json.writeValueAsString(Map.of("choices",List.of(Map.of("finish_reason","stop","message",Map.of("content",plan)))));
        server.expect(requestTo("https://test.invalid/v1/chat/completions"))
          .andExpect(content().string(org.hamcrest.Matchers.containsString("educationalExplanations")))
          .andRespond(withSuccess(response,MediaType.APPLICATION_JSON));
        var result=ConversationComposer.compose(r,r.description(),List.of(),List.of(),List.of(),"test","openai/gpt-oss-120b","https://test.invalid/v1","GROQ_RAG",builder,json,0,0);
        assertTrue(result.get("summary").toString().contains("Hot, humid conditions"));
        assertEquals(id.equals("heat")?"GROQ_CONTEXT":"AI_PROVIDER_UNAVAILABLE",result.get("serviceMode"));
        if(id.equals("heat")) {
          assertFalse(result.get("summary").toString().contains("sudden change in feed"));
          assertEquals(1,((List<?>)result.get("educationSources")).size());
        }
        server.verify();
      } catch (com.fasterxml.jackson.core.JsonProcessingException e) {throw new AssertionError(e);}
    }
  }

  @Test void followupDoesNotRepeatPreviouslyDeliveredEducationButWhyStillExplains() {
    var r=request("My cow is eating less.","en");
    var first=ConversationEngine.respond(r,r.description(),List.of(),false);
    var history=List.of(farmer(r.description()),Map.of("sender","ASSISTANT","body",first.get("summary").toString()),farmer("I changed the feed yesterday."));
    var update=ConversationEngine.respond(r,"I changed the feed yesterday.",history,false);
    assertTrue(update.get("summary").toString().contains("timing of that change"));
    assertFalse(update.get("summary").toString().contains("sudden change in feed quality"));
    assertTrue(((List<?>)update.get("educationSources")).isEmpty());
    assertTrue(ConversationEngine.respond(r,"Why?",history,false).get("summary").toString().contains("sudden change in feed quality"));
  }
}
