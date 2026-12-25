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
    @Test void doesNotAskAgainForReportedTimingOrBreathing(){
        for (var r:List.of(report("en","Eating less since yesterday, breathing normally"),
                report("te","నిన్న ఆకలి తగ్గింది, శ్వాస మామూలుగా ఉంది"))) {
            var available=ObservationQuestions.available(r);
            assertFalse(available.contains("onset"));
            assertFalse(available.contains("breathing"));
            assertTrue(available.contains("intakeChange"));
        }
    }
    @Test void supportsTeluguObservationsAndQuestions(){
        var r=report("te","ఆకలి తగ్గింది, పాల ఉత్పత్తి తగ్గింది");
        assertTrue(ObservationQuestions.available(r).containsAll(List.of("intakeChange","milkChange")));
        assertTrue(ObservationTopics.summary(r,true).contains("మేత"));
        assertTrue(ObservationQuestions.text("milkChange",true).contains("పాల"));
    }
}