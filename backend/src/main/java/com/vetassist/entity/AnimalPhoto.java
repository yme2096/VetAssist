package com.vetassist.entity;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="animal_photos")
public class AnimalPhoto {
 @Id @Column(name="animal_id") public Long id;
 @MapsId @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="animal_id") public Animal animal;
 @Column(name="image_data",nullable=false,columnDefinition="bytea") public byte[] imageData;
 @Column(name="updated_at",nullable=false) public Instant updatedAt;
}
