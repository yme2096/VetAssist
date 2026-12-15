package com.vetassist.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuestMessageRequest(@NotBlank @Size(max = 1000) String message) { }
