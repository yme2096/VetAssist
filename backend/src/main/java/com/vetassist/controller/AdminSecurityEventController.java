package com.vetassist.controller;
import com.vetassist.entity.SecurityEvent;import com.vetassist.service.SecurityEventService;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;import java.time.Instant;import java.util.List;
@RestController @RequestMapping("/api/admin/security-events") @PreAuthorize("hasRole('ADMIN')") public class AdminSecurityEventController{
 private final SecurityEventService events;public AdminSecurityEventController(SecurityEventService events){this.events=events;}
 public record EventView(Long id,String eventType,String subjectHash,String sourceIp,Instant createdAt){}
 @GetMapping public List<EventView> list(){return events.recent().stream().map(e->new EventView(e.id,e.eventType,e.subjectHash,e.sourceIp,e.createdAt)).toList();}
}
