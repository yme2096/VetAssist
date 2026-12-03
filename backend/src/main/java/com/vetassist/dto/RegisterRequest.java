package com.vetassist.dto;
import jakarta.validation.constraints.*;
public record RegisterRequest(@NotBlank @Size(max=120) String fullName,@NotBlank @Email @Size(max=254) String email,@NotBlank @Size(min=10,max=72) String password,@Size(max=30) String phone,boolean syntheticDemoConsent) {}
