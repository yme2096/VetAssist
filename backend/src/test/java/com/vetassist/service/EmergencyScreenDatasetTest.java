package com.vetassist.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.vetassist.dto.AssessmentRequest;
import java.util.*;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import static org.junit.jupiter.api.Assertions.*;

class EmergencyScreenDatasetTest {
    record Example(String text,List<String> keys) {}
    static Stream<Example> examples() throws Exception {
        try(var in=EmergencyScreenDatasetTest.class.getResourceAsStream("/emergency-screen-cases.json")){
            return new ObjectMapper().readValue(in,new TypeReference<List<Example>>(){}).stream();
        }
    }
    @ParameterizedTest(name="{index}: {0}") @MethodSource("examples")
    void screensSharedFarmerDescriptions(Example example){
        var r=new AssessmentRequest("Cow",null,null,null,null,List.of(),example.text(),"UNKNOWN",
                null,null,null,null,null,null,null,"en");
        assertEquals(example.keys(),new EmergencyDetector().triggeredObservations(r).stream().map(EmergencyDetector.Trigger::key).toList());
    }
}