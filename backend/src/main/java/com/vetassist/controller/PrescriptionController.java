package com.vetassist.controller;
import com.vetassist.dto.PrescriptionRequest;import com.vetassist.service.PrescriptionService;import jakarta.validation.Valid;import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/consultations/{consultationId}/prescriptions") public class PrescriptionController{
 private final PrescriptionService service;public PrescriptionController(PrescriptionService service){this.service=service;}
 @PostMapping public ResponseEntity<Map<String,Object>> issue(@PathVariable Long consultationId,@Valid @RequestBody PrescriptionRequest request){return ResponseEntity.status(HttpStatus.CREATED).body(service.issue(consultationId,request));}
 @GetMapping public List<Map<String,Object>> list(@PathVariable Long consultationId){return service.list(consultationId);}
 @GetMapping("/{prescriptionId}/pdf") public ResponseEntity<byte[]> pdf(@PathVariable Long consultationId,@PathVariable Long prescriptionId){return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename("vetassist-prescription-"+prescriptionId+".pdf").build().toString()).body(service.pdf(consultationId,prescriptionId));}
}
