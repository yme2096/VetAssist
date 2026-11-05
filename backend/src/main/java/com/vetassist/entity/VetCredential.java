package com.vetassist.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity @Table(name="vet_credentials")
public class VetCredential {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @OneToOne(optional=false) @JoinColumn(name="veterinarian_id",nullable=false,unique=true) public AppUser veterinarian;
 @Column(nullable=false) public String documentName;
 @Column(nullable=false,length=100) public String contentType;
 @Column(nullable=false,columnDefinition="bytea") public byte[] documentData;
 @Column(nullable=false) public Instant submittedAt=Instant.now();
 public Instant reviewedAt;
 @Column(length=1000) public String reviewNote;
}
