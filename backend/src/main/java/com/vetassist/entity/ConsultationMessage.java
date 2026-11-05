package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="consultation_messages") public class ConsultationMessage {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="consultation_id",nullable=false) public Consultation consultation;
 @ManyToOne(optional=false) @JoinColumn(name="sender_id",nullable=false) public AppUser sender;
 @Column(nullable=false,length=4000) public String body;
 @Column(nullable=false) public Instant createdAt=Instant.now();
}
