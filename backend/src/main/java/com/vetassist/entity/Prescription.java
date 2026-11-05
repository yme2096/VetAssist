package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;import java.util.*;
@Entity @Table(name="prescriptions") public class Prescription{
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(optional=false) @JoinColumn(name="consultation_id",nullable=false) public Consultation consultation;
 @ManyToOne(optional=false) @JoinColumn(name="animal_id",nullable=false) public Animal animal;
 @ManyToOne(optional=false) @JoinColumn(name="farmer_id",nullable=false) public AppUser farmer;
 @ManyToOne(optional=false) @JoinColumn(name="veterinarian_id",nullable=false) public AppUser veterinarian;
 @Column(length=3000) public String notes;@Column(nullable=false) public Instant issuedAt=Instant.now();
 @OneToMany(mappedBy="prescription",cascade=CascadeType.ALL,orphanRemoval=true) public List<PrescriptionItem> items=new ArrayList<>();
}
