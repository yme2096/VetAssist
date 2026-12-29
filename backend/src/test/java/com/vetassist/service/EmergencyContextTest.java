package com.vetassist.service;

import com.vetassist.ai.*;
import com.vetassist.dto.AssessmentRequest;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class EmergencyContextTest {
 private final EmergencyDetector detector=new EmergencyDetector();
 private AssessmentRequest request(String language,String text){
  return new AssessmentRequest("Cow","","",null,"UNKNOWN",List.of(),text,"UNKNOWN","UNKNOWN","UNKNOWN",null,null,null,null,null,language);
 }
 @Test void reportedScenarioAddsFeverWithoutDiagnosing(){
  var r=request("en","Its stomach has been bloated since last night and it has fever. What first aid should I provide? There is no veterinarian near me now.");
  var triggers=detector.triggeredObservations(r);
  assertEquals(List.of("BLOAT"),triggers.stream().map(EmergencyDetector.Trigger::key).toList());
  var guidance=EmergencyGuidance.forAssessment(r,triggers);
  assertTrue(guidance.get("additionalObservations").toString().contains("Fever"));
  assertTrue(guidance.get("followUpQuestions").toString().contains("temperature"));
  assertTrue(guidance.get("summary").toString().contains("Contact a veterinarian"));
  String reply=EmergencyContext.followUp(r,"The swelling is increasing and she has fever",triggers);
  assertTrue(reply.contains("swelling is increasing"));assertTrue(reply.contains("reported fever"));
  assertTrue(reply.contains("government veterinary hospital"));
 }
 @Test void teluguAndNegationAreHandled(){
  var r=request("te","ఆవు పొట్ట నిన్న రాత్రి నుంచి ఉబ్బింది, జ్వరం ఉంది");
  var t=detector.triggeredObservations(r);
  assertFalse(EmergencyContext.additionalObservations(r,t).isEmpty());
  assertTrue(EmergencyContext.followUp(r,"శ్వాసలో ఇబ్బంది ఉంది",t).contains("శ్వాసలో ఇబ్బంది"));
  assertFalse(EmergencyContext.feverMentioned("No fever"));
  assertFalse(EmergencyContext.feverMentioned("జ్వరం లేదు"));
 }
 @Test void questionsDoNotBecomeSymptomsAndKnownFactsAreNotAskedAgain(){
  var r=request("en","My cow stomach is bloated since last night");
  var updated=EmergencyContext.withObservation(r,"It is not taking breath");
  var triggers=detector.triggeredObservations(updated);
  assertTrue(triggers.stream().anyMatch(t->t.key().equals("BREATHING")));
  for(String q:List.of("What should I do?","What if the doctor is unavailable?","What precautions should I take?"))
   assertEquals(updated.description(),EmergencyContext.withObservation(updated,q).description());
  assertFalse(EmergencyContext.unanswered(updated,triggers).contains("breathing"));
  assertFalse(EmergencyContext.unanswered(updated,triggers).contains("onset"));
  assertEquals("NO_VET",EmergencyContext.intent("What if the doctor is unavailable?"));
  assertEquals("PRECAUTIONS",EmergencyContext.intent("What precautions should I take?"));
 }
 @Test void optionalQuestionsNeverCallProviderWithoutConsentOrConfiguration(){
  var ai=org.mockito.Mockito.mock(AIService.class);
  var r=request("en","My cow is bloated");
  var triggers=detector.triggeredObservations(r);
  assertEquals("AI_CONSENT_REQUIRED",EmergencyConversationQuestions.select("test-consent",r,triggers,List.of(),ai,true,false).get("serviceMode"));
  assertEquals("AI_NOT_CONFIGURED",EmergencyConversationQuestions.select("test-disabled",r,triggers,List.of(),ai,false,true).get("serviceMode"));
  org.mockito.Mockito.verifyNoInteractions(ai);
 }
 @Test void optionalQuestionsRejectUntrustedProviderProseAndKnownFacts(){
  var ai=org.mockito.Mockito.mock(AIService.class);
  var r=request("en","My cow is bloated since last night and is not breathing");
  var triggers=detector.triggeredObservations(r);
  org.mockito.Mockito.when(ai.selectObservationQuestions(r,List.of())).thenReturn(
     Map.of("serviceMode","GROQ_OBSERVATIONS","questionIds",List.of("breathing","onset","temperature")));
  var result=EmergencyConversationQuestions.select("test-selection",r,triggers,List.of(),ai,true,true);
  assertEquals(List.of(ObservationQuestions.text("temperature",false)),result.get("questions"));
 }
 @Test void directCurrentEmergencyQuestionsAreScreenedWithoutSavingThemAsSymptoms(){
  var r=request("en","My cow is eating less");
  String q="Why is my cow not breathing?";
  var updated=EmergencyContext.withObservation(r,q);
  assertEquals(r.description(),updated.description());
  var screening=EmergencyContext.forScreening(r,updated,q);
  assertTrue(detector.triggeredObservations(screening).stream().anyMatch(t->t.key().equals("BREATHING")));
  String hypothetical="What if my cow stops breathing?";
  assertTrue(detector.triggeredObservations(EmergencyContext.forScreening(r,updated,hypothetical)).isEmpty());
 }
 @Test void providerFailureCannotChangeEmergencyStatus(){
  var ai=org.mockito.Mockito.mock(AIService.class);
  var r=request("te","ఆవు పొట్ట ఉబ్బింది");
  var triggers=detector.triggeredObservations(r);
  org.mockito.Mockito.when(ai.selectObservationQuestions(r,List.of())).thenThrow(new IllegalStateException("offline"));
  assertEquals("AI_PROVIDER_UNAVAILABLE",EmergencyConversationQuestions.select("test-outage",r,triggers,List.of(),ai,true,true).get("serviceMode"));
  assertFalse(triggers.isEmpty());
 }
}
