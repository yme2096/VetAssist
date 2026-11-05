package com.vetassist.controller;
import com.vetassist.service.ConsultationService;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/consultations") public class ConsultationController{
 private final ConsultationService service;public ConsultationController(ConsultationService service){this.service=service;}
 @PostMapping public Map<String,Object> request(@RequestBody Request r){return service.request(r.subject(),r.details(),r.animalId());}
 @GetMapping public List<Map<String,Object>> list(){return service.list();}
 @GetMapping("/available") public List<Map<String,Object>> available(){return service.available();}
 @GetMapping("/availability") public Map<String,Object> availability(){return service.availability();}
 @PutMapping("/availability") public Map<String,Object> availability(@RequestBody Availability request){return service.setAvailability(request.availableForConsultations());}
 @PostMapping("/{id}/accept") public Map<String,Object> accept(@PathVariable Long id){return service.accept(id);}
 @PostMapping("/{id}/decline") public Map<String,Object> decline(@PathVariable Long id){return service.decline(id);}
 @PostMapping("/{id}/complete") public Map<String,Object> complete(@PathVariable Long id){return service.complete(id);}
 @GetMapping("/{id}/messages") public List<Map<String,Object>> messages(@PathVariable Long id){return service.messages(id);}
 @PostMapping("/{id}/messages") public Map<String,Object> send(@PathVariable Long id,@RequestBody Message m){return service.send(id,m.body());}
 public record Request(String subject,String details,Long animalId){} public record Message(String body){} public record Availability(boolean availableForConsultations){}
}
