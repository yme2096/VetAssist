package com.vetassist.controller;

import com.vetassist.entity.VetCredential;
import com.vetassist.service.VetVerificationService;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.Map;

@RestController @RequestMapping("/api") public class VetVerificationController {
 private final VetVerificationService service;
 public VetVerificationController(VetVerificationService service){this.service=service;}
 @GetMapping("/veterinarian/verification") @org.springframework.security.access.prepost.PreAuthorize("hasRole('VETERINARIAN')") public Map<String,Object> status(){return service.myStatus();}
 @PostMapping(value="/veterinarian/credentials",consumes=MediaType.MULTIPART_FORM_DATA_VALUE) public Map<String,Object> submit(@RequestParam String license,@RequestParam String practiceAddress,@RequestPart MultipartFile file)throws IOException{return service.submit(license,practiceAddress,file);}
 @GetMapping("/admin/veterinarians") public Object pending(){return service.pending();}
 @PostMapping("/admin/veterinarians/{id}/decision") public Map<String,Object> decide(@PathVariable Long id,@RequestBody Decision d){return service.decide(id,d.approve(),d.note());}
 @GetMapping("/admin/veterinarians/{id}/credential") public ResponseEntity<byte[]> credential(@PathVariable Long id){VetCredential d=service.document(id);return ResponseEntity.ok().contentType(MediaType.parseMediaType(d.contentType)).header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment().filename(d.documentName).build().toString()).body(d.documentData);}
 public record Decision(boolean approve,String note){}
}
