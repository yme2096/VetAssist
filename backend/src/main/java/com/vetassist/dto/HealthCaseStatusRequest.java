package com.vetassist.dto;

import jakarta.validation.constraints.Pattern;

public record HealthCaseStatusRequest(
        @Pattern(regexp = "ONGOING|AWAITING_VETERINARIAN|RECOVERING|RESOLVED") String status) { }
