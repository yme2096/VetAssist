package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="emergency_events") public class EmergencyEvent{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="farmer_id",nullable=false) public AppUser farmer;
 @OneToOne(optional=false) @JoinColumn(name="assessment_id",nullable=false,unique=true) public HealthAssessment assessment;
 @OneToOne @JoinColumn(name="consultation_id",unique=true) public Consultation consultation;
 @Column(nullable=false,length=20) public String status="DETECTED";
 @Column(nullable=false) public Instant detectedAt=Instant.now();public Instant escalatedAt;public Instant acceptedAt;public Instant completedAt;@Column(nullable=false) public Instant updatedAt=Instant.now();
}
