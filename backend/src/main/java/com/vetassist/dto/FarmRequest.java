package com.vetassist.dto;
import jakarta.validation.constraints.*;
public record FarmRequest(@NotBlank @Size(max=120) String name,@Size(max=120) String village,@Size(max=120) String district,@Size(max=120) String state,@DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,@DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,@DecimalMin("0.0") @DecimalMax("1000000.0") Double farmSizeAcres) {}
