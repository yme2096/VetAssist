package com.vetassist.controller;

import com.vetassist.service.ClinicalReviewService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/emergency-protocols")
public class EmergencyProtocolCatalogController {
    private final ClinicalReviewService clinical;
    public EmergencyProtocolCatalogController(ClinicalReviewService clinical) { this.clinical = clinical; }

    // Public, non-personal clinical content only. Clients must honor the short offline lease.
    @GetMapping("/catalog")
    public ResponseEntity<Map<String,Object>> catalog() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(clinical.publicCatalog(Duration.ofHours(6)));
    }
}
