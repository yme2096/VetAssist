package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="security_events") public class SecurityEvent{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(name="event_type",nullable=false,length=60) public String eventType;
 @Column(name="subject_hash",length=64) public String subjectHash;
 @Column(name="source_ip",length=64) public String sourceIp;
 @Column(name="created_at",nullable=false,updatable=false) public Instant createdAt=Instant.now();
}
