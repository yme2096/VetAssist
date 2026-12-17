package com.vetassist.dto;

import jakarta.validation.constraints.*;

public record AnimalRequest(
        @NotBlank @Size(max=120) String name,
        @NotBlank @Size(max=60) String animalType,
        @Size(max=120) String breed,
        @DecimalMin("0.0") @DecimalMax("80.0") Double age,
        @Size(max=20) String sex,
        @DecimalMin("0.0") @DecimalMax("5000.0") Double weight,
        @Size(max=60) String pregnancyStatus,
        @Size(max=2000) String notes,@Size(max=120) String milkProductionStatus,@Size(max=2000) String medicalConditions,@Size(max=2000) String currentMedicines) { public AnimalRequest(String name,String animalType,String breed,Double age,String sex,Double weight,String pregnancyStatus,String notes){this(name,animalType,breed,age,sex,weight,pregnancyStatus,notes,null,null,null);} }
