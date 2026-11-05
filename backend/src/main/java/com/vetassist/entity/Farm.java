package com.vetassist.entity;
import jakarta.persistence.*;import java.time.Instant;
@Entity @Table(name="farms",uniqueConstraints=@UniqueConstraint(columnNames="owner_id"))
public class Farm {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="owner_id",nullable=false,unique=true) public AppUser owner;
 @Column(nullable=false,length=120) public String name;
 @Column(length=120) public String village;
 @Column(length=120) public String district;
 @Column(length=120) public String state;
 public Double latitude;public Double longitude;public Double farmSizeAcres;
 @Column(nullable=false) public Instant createdAt=Instant.now();
}
