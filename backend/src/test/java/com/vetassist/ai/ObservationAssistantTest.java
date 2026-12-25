package com.vetassist.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.dto.AssessmentRequest;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.http.MediaType;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class ObservationAssistantTest {
    private AssessmentRequest report(String language) {
        return new AssessmentRequest("Cow","Test",null,null,null,List.of("Cough"),"Occasional cough",
                "UNKNOWN",null,null,null,true,null,false,null,language);
    }
    @Test void selectsOnlyKnownQuestionsWithoutPublishingModelProse() {
        var builder=RestClient.builder(); var server=MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://example.test/chat/completions"))
            .andExpect(header("Authorization","Bearer synthetic-key"))
            .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"questionIds\\\":[\\\"temperature\\\"]}\"}}]}",MediaType.APPLICATION_JSON));
        var ai=new OpenAiRagAIService("synthetic-key","test","https://example.test",new ObjectMapper(),builder,0,0,"GROQ_RAG");
        var selection=ai.selectObservationQuestions(report("te"),List.of("Prior synthetic report"));
        assertEquals("GROQ_OBSERVATIONS",selection.get("serviceMode"));
        assertTrue(ObservationQuestions.text("temperature",true).contains("ఉష్ణోగ్రత")); server.verify();
    }
    @Test void rejectsFreeTextAndUnknownQuestionIds() {
        var builder=RestClient.builder(); var server=MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("https://example.test/chat/completions"))
            .andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"questionIds\\\":[\\\"give medicine\\\"]}\"}}]}",MediaType.APPLICATION_JSON));
        var ai=new OpenAiRagAIService("synthetic-key","test","https://example.test",new ObjectMapper(),builder,0,0,"GROQ_RAG");
        assertEquals("AI_PROVIDER_UNAVAILABLE",ai.selectObservationQuestions(report("en"),List.of()).get("serviceMode"));
        server.verify();
    }
    @Test void missingKeyNeverCallsProvider() {
        var builder=RestClient.builder(); var server=MockRestServiceServer.bindTo(builder).build();
        var ai=new OpenAiRagAIService("","test","https://example.test",new ObjectMapper(),builder,0,0,"GROQ_RAG");
        assertEquals("AI_NOT_CONFIGURED",ai.selectObservationQuestions(report("en"),List.of()).get("serviceMode"));
        server.verify();
    }
}