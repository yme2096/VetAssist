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
}
