package com.vetassist.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="app_users", uniqueConstraints=@UniqueConstraint(columnNames="email"))
public class AppUser {
 public Long getId(){return id;}
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @Column(nullable=false,length=254) public String email;
 @Column(nullable=false) public String passwordHash;
 @Column(nullable=false,length=120) public String fullName;
 @Column(length=30) public String phone;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=20) public UserRole role;
 @Column(nullable=false) public boolean active=true;
 @Column(name="email_verified",nullable=false) public boolean emailVerified=false;
 @Column(name="available_for_consultations",nullable=false) public boolean availableForConsultations=true;
 @Column(nullable=false,length=20) public String verificationStatus="NOT_REQUIRED";
 @Column(length=120) public String professionalLicense;
 @Column(length=120) public String practiceAddress;
 @Column(length=160) public String clinicName;
 @Column(name="contact_sharing_consented",nullable=false) public boolean contactSharingConsented=false;
 public Instant contactSharingUpdatedAt;
 public Double clinicLatitude;
 public Double clinicLongitude;
 @Column(nullable=false,updatable=false) public Instant createdAt=Instant.now();
}
