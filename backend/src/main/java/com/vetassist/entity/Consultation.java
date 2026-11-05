package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="consultations") public class Consultation {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="farmer_id",nullable=false) public AppUser farmer;
 @ManyToOne @JoinColumn(name="veterinarian_id") public AppUser veterinarian;
 @ManyToOne @JoinColumn(name="animal_id") public Animal animal;
 @ManyToOne @JoinColumn(name="assessment_id") public HealthAssessment assessment;
 @Column(nullable=false) public boolean emergency=false;
 @Column(nullable=false,length=160) public String subject;
 @Column(nullable=false,length=3000) public String details;
 @Column(nullable=false,length=20) public String status="REQUESTED";
 @Column(nullable=false) public Instant createdAt=Instant.now();
 @Column(nullable=false) public Instant updatedAt=Instant.now();
}
