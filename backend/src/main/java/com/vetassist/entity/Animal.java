package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity public class Animal {@Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;@ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(nullable=false) public AppUser owner;public String name;public String animalType;public String breed;public Double age;public String sex;public Double weight;public String pregnancyStatus;@Column(length=2000) public String notes;public Instant createdAt=Instant.now();}
