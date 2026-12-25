package com.vetassist.ai;

import com.vetassist.dto.AssessmentRequest;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ObservationTopicsTest {
    private AssessmentRequest report(String language,String description){
        return new AssessmentRequest("Cow","Synthetic",null,null,null,List.of(),description,
            "UNKNOWN","UNKNOWN","UNKNOWN",null,null,null,null,null,language);
    }
    @Test void asksAboutReportedObservationsWithoutDiagnosing(){
        var r=report("en","Eating less and milk production dropped");
        assertTrue(ObservationQuestions.available(r).containsAll(List.of("intakeChange","milkChange")));
        assertTrue(ObservationTopics.summary(r,false).contains("feeding"));
        assertTrue(ObservationTopics.summary(r,false).contains("milk production"));
        assertTrue(ObservationQuestions.text("intakeChange",false).contains("eating"));
    }
    @Test void supportsTeluguObservationsAndQuestions(){
        var r=report("te","ఆకలి తగ్గింది, పాల ఉత్పత్తి తగ్గింది");
        assertTrue(ObservationQuestions.available(r).containsAll(List.of("intakeChange","milkChange")));
        assertTrue(ObservationTopics.summary(r,true).contains("మేత"));
        assertTrue(ObservationQuestions.text("milkChange",true).contains("పాల"));
    }
}