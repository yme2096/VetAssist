package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="email_outbox") public class EmailOutbox{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,length=254) public String recipient;
 @Column(nullable=false,length=200) public String subject;
 @Column(nullable=false,columnDefinition="TEXT") public String body;
 @Column(nullable=false,length=16) public String status="PENDING";
 @Column(nullable=false) public int attempts=0;
 @Column(name="next_attempt_at",nullable=false) public Instant nextAttemptAt=Instant.now();
 @Column(name="delivered_at") public Instant deliveredAt;
 @Column(name="last_error",length=500) public String lastError;
 @Column(name="created_at",nullable=false,updatable=false) public Instant createdAt=Instant.now();
}
