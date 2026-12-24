package com.vetassist.controller;

import com.vetassist.service.RecommendationReviewService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/clinical-review")
public class RecommendationReviewController {
    private final RecommendationReviewService service;
    public RecommendationReviewController(RecommendationReviewService service){this.service=service;}
    public record Review(boolean approve,String note,String language) {}
    public record Publication(String note,boolean confirmed) {}
    @PostMapping("/{id}/recommendations/{key}/review")
    public ResponseEntity<Void> review(@PathVariable Long id,@PathVariable String key,@RequestBody Review request){
        service.decide(id,key,request.language(),request.approve(),request.note());return ResponseEntity.noContent().build();
    }
    @PostMapping("/{id}/publish")
    public ResponseEntity<Void> publish(@PathVariable Long id,@RequestBody Publication request){
        service.publish(id,request.note(),request.confirmed());return ResponseEntity.noContent().build();
    }
}