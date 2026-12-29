package com.vetassist.controller;

import com.vetassist.dto.AssessmentRequest;
import com.vetassist.dto.AssessmentResponse;
import com.vetassist.service.AssessmentService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/health-assessments")
@org.springframework.security.access.prepost.PreAuthorize("hasRole('FARMER')")
public class HealthAssessmentController {
    private final AssessmentService service;
    public HealthAssessmentController(AssessmentService service) { this.service = service; }

    @PostMapping public ResponseEntity<AssessmentResponse> create(@Valid @RequestBody AssessmentRequest request, @RequestHeader(name="X-Submission-Key",required=false) String key) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOnce(request,null,null,key));
    }
    @PostMapping(value="/with-image", consumes=MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AssessmentResponse> createWithImage(
            @RequestPart("assessment") @Valid AssessmentRequest request,
            @RequestPart(value="image", required=false) org.springframework.web.multipart.MultipartFile image, @RequestHeader(name="X-Submission-Key",required=false) String key) throws java.io.IOException {
        byte[] data = null; String type = null;
        if (image != null && !image.isEmpty()) {
            if (image.getSize() > 3 * 1024 * 1024) throw new IllegalArgumentException("Image must be 3 MB or smaller");
            data = image.getBytes();
            if (data.length >= 8 && data[0] == (byte)137 && data[1] == 80 && data[2] == 78 && data[3] == 71) type = "image/png";
            else if (data.length >= 3 && (data[0]&255)==255 && (data[1]&255)==216 && (data[2]&255)==255) type = "image/jpeg";
            else throw new IllegalArgumentException("Only valid JPEG or PNG images are accepted");
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(service.createOnce(request, data, type,key));
    }
    @GetMapping("/{id}/reviewed-precautions")
    public Map<String,Object> reviewedPrecautions(@PathVariable Long id) { return service.reviewedPrecautions(id); }
    @PostMapping("/{id}/emergency-questions")
    public Map<String,Object> emergencyQuestions(@PathVariable Long id,
            @RequestParam(defaultValue="false") boolean allowAiProcessing) {
        return service.emergencyQuestions(id,allowAiProcessing);
    }
    @PostMapping("/{id}/emergency-explanation")
    public Map<String,Object> emergencyExplanation(@PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean allowAiProcessing) {
        return service.emergencyExplanation(id, allowAiProcessing);
    }
    @PostMapping("/{id}/messages")
    public Map<String,Object> message(@PathVariable Long id, @Valid @RequestBody com.vetassist.dto.HealthCaseMessageRequest request, @RequestHeader(name="X-Submission-Key",required=false) String key) {
        return service.addMessage(id, request.message(), request.allowAiProcessing(),key);
    }
    @PatchMapping("/{id}/status")
    public Map<String,Object> status(@PathVariable Long id, @Valid @RequestBody com.vetassist.dto.HealthCaseStatusRequest request) {
        return service.updateStatus(id, request.status());
    }
    @GetMapping public List<AssessmentResponse> all() { return service.all(); }
    @GetMapping("/{id}") public AssessmentResponse one(@PathVariable Long id) { return service.one(id); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
}
