package com.vetassist.dto;
import com.vetassist.entity.Animal;import java.time.Instant;
public record AnimalResponse(Long id,String name,String animalType,String breed,Double age,String sex,Double weight,String pregnancyStatus,String notes,Instant createdAt,String milkProductionStatus,String medicalConditions,String currentMedicines){public static AnimalResponse from(Animal a){return new AnimalResponse(a.id,a.name,a.animalType,a.breed,a.age,a.sex,a.weight,a.pregnancyStatus,a.notes,a.createdAt,a.milkProductionStatus,a.medicalConditions,a.currentMedicines);}}
