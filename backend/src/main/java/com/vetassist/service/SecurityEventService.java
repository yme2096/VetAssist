package com.vetassist.service;
import com.vetassist.entity.SecurityEvent;import com.vetassist.repository.SecurityEventRepository;import org.springframework.stereotype.Service;import org.springframework.transaction.annotation.Transactional;import java.nio.charset.StandardCharsets;import java.security.MessageDigest;import java.util.HexFormat;
@Service public class SecurityEventService{
 private final SecurityEventRepository repo;public SecurityEventService(SecurityEventRepository repo){this.repo=repo;}
 @Transactional public void record(String type,String subject,String ip){SecurityEvent e=new SecurityEvent();e.eventType=type;e.subjectHash=subject==null||subject.isBlank()?null:hash(subject.trim().toLowerCase(java.util.Locale.ROOT));e.sourceIp=ip==null?null:ip.substring(0,Math.min(ip.length(),64));repo.save(e);}
 @Transactional(readOnly=true) public java.util.List<SecurityEvent> recent(){return repo.findTop100ByOrderByCreatedAtDesc();}
 private String hash(String value){try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
