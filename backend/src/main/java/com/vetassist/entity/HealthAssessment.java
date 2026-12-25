package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;import java.util.*;
@Entity public class HealthAssessment {
 public Long getId(){return id;}
 @Column(name="submission_key",length=36) public String submissionKey;
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(nullable=false) public AppUser owner;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="animal_id") public Animal animal;
 public String animalName;public String animalType;public String breed;public Double age;public String sex;
 @ElementCollection public List<String> symptoms=new ArrayList<>();@Column(length=3000) public String description;
 public String duration;public String eatingStatus;public String drinkingStatus;public Boolean standingNormally;public Boolean breathingNormal;public Double temperature;public Boolean gettingWorse;public Boolean otherAnimalsAffected;
 @Column(nullable=false,length=10) public String language="en";@Column(length=100) public String imageContentType;@Column(columnDefinition="bytea") public byte[] imageData;
 public String riskLevel;public String vetRecommendation;public Boolean emergency;@Column(length=12000) public String aiResult;@Column(nullable=false,length=32) public String caseStatus="ONGOING";public Instant createdAt=Instant.now();
}
