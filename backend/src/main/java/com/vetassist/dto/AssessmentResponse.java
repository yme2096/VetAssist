package com.vetassist.dto;import java.time.Instant;import java.util.*;
public record AssessmentResponse(Long id,String animalName,String animalType,List<String> symptoms,String riskLevel,String vetRecommendation,Boolean emergency,Long emergencyEventId,Map<String,Object> result,Instant createdAt,Long animalId){}
