package com.vetassist.controller;

import com.vetassist.dto.GuestAssessmentRequest;
import com.vetassist.dto.GuestMessageRequest;
import com.vetassist.service.GuestHealthCaseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/guest/health-cases")
public class GuestHealthCaseController {
    private final GuestHealthCaseService service;
    public GuestHealthCaseController(GuestHealthCaseService service) { this.service = service; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> create(@Valid @RequestBody GuestAssessmentRequest request, jakarta.servlet.http.HttpServletRequest servletRequest) {
        return service.create(request.assessment(), request.allowAiProcessing(), servletRequest.getRemoteAddr());
    }
    @GetMapping("/{id}")
    public Map<String, Object> get(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token) {
        return service.get(id, token);
    }
    @PostMapping("/{id}/messages")
    public Map<String, Object> message(@PathVariable UUID id,
            @RequestHeader(name = "X-Guest-Session", required = false) String token,
            @Valid @RequestBody GuestMessageRequest request) {
        return service.message(id, token, request.message());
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
