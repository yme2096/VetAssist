package com.vetassist.controller;
import com.vetassist.entity.EmailOutbox;import com.vetassist.repository.EmailOutboxRepository;import org.springframework.data.domain.PageRequest;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.transaction.annotation.Transactional;import org.springframework.web.bind.annotation.*;import java.time.Instant;import java.util.*;
@RestController @RequestMapping("/api/admin/email-delivery") @PreAuthorize("hasRole('ADMIN')") public class AdminEmailController{
 private final EmailOutboxRepository outbox;public AdminEmailController(EmailOutboxRepository outbox){this.outbox=outbox;}
 public record DeliveryView(Long id,String recipient,String subject,String status,int attempts,Instant nextAttemptAt,Instant deliveredAt,String lastError,Instant createdAt){}
 @GetMapping public List<DeliveryView> list(){return outbox.findTop100ByOrderByCreatedAtDesc().stream().map(this::view).toList();}
 @PostMapping("/{id}/retry") @Transactional public DeliveryView retry(@PathVariable Long id){EmailOutbox e=outbox.findById(id).orElseThrow(()->new NoSuchElementException("Delivery not found"));if(!e.status.equals("DEAD"))throw new IllegalArgumentException("Only dead-letter deliveries can be retried");e.status="PENDING";e.attempts=0;e.nextAttemptAt=Instant.now();e.lastError=null;return view(e);}
 private DeliveryView view(EmailOutbox e){return new DeliveryView(e.id,e.recipient,e.subject,e.status,e.attempts,e.nextAttemptAt,e.deliveredAt,e.lastError,e.createdAt);}
}
