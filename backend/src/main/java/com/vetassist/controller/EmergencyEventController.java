package com.vetassist.controller;
import com.vetassist.service.EmergencyEscalationService;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/emergency-events") @org.springframework.security.access.prepost.PreAuthorize("hasRole('FARMER')") public class EmergencyEventController{
 private final EmergencyEscalationService service;public EmergencyEventController(EmergencyEscalationService service){this.service=service;}
 @GetMapping public List<Map<String,Object>> mine(){return service.mine();}
 @PostMapping("/{id}/escalate") public Map<String,Object> escalate(@PathVariable Long id){return service.escalate(id);}
}
