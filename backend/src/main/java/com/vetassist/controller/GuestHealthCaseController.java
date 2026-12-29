package com.vetassist.controller;

import com.vetassist.dto.GuestAssessmentRequest;
import com.vetassist.dto.GuestMessageRequest;
import com.vetassist.service.GuestHealthCaseService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletResponse;
import com.vetassist.service.EmergencyDetector;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/guest/health-cases")
public class GuestHealthCaseController {
    private final GuestHealthCaseService service;
    private final EmergencyDetector detector;

    public GuestHealthCaseController(GuestHealthCaseService service, EmergencyDetector detector) {
        this.service = service;
        this.detector = detector;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody GuestAssessmentRequest request,
            jakarta.servlet.http.HttpServletRequest servletRequest, HttpServletResponse response,
            @CookieValue(name="va_guest_seen", required=false) String seen,
            @RequestHeader(name="X-Guest-Check-Used",required=false) String clientSeen, @RequestHeader(name="X-Guest-Request-Token",required=false) String key) {
        // A first-response marker for this browser only. It never authorizes access to a case.
        // Screen before enforcing the gate, even when a previous guest case expired or was claimed.
        var existing=service.existingSubmission(key);
        if (existing.isEmpty() && ("1".equals(seen) || "1".equals(clientSeen)) && detector.triggeredObservations(request.assessment()).isEmpty()) {
            return ResponseEntity.status(HttpStatus.PRECONDITION_REQUIRED).body(Map.of("registrationRequired", true));
        }
        var result = existing.orElseGet(()->service.create(request.assessment(), request.allowAiProcessing(), servletRequest.getRemoteAddr(),key));
        if (!Boolean.TRUE.equals(result.get("emergency"))) {
            var marker = ResponseCookie.from("va_guest_seen", "1")
                    .path("/api/guest/health-cases").maxAge(java.time.Duration.ofHours(24))
                    .httpOnly(true).sameSite("Lax")
                    .secure(servletRequest.isSecure() || "https".equalsIgnoreCase(servletRequest.getHeader("X-Forwarded-Proto")))
                    .build();
            response.addHeader("Set-Cookie", marker.toString());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }
    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token) {
        return service.get(id, token);
    }
    @PostMapping("/{id}/messages")
    public Map<String, Object> message(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token,
            @Valid @RequestBody GuestMessageRequest request, @RequestHeader(name="X-Submission-Key",required=false) String key) {
        return service.message(id, token, request.message(),key);
    }
    @PostMapping("/{id}/emergency-questions")
    public Map<String,Object> emergencyQuestions(@PathVariable UUID id,
            @RequestHeader(name="X-Guest-Session",required=false) String token,
            @RequestParam(defaultValue="false") boolean allowAiProcessing) {
        return service.emergencyQuestions(id,token,allowAiProcessing);
    }
    @GetMapping("/{id}/reviewed-precautions")
    public Map<String, Object> reviewedPrecautions(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token) {
        return service.reviewedPrecautions(id, token);
    }

    @PostMapping("/{id}/claim")
    @PreAuthorize("hasRole('FARMER')")
    public Map<String, Object> claim(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token,
            @RequestParam(required = false) Long animalId) {
        return service.claim(id, token, animalId);
    }
}
