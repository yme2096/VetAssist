package com.vetassist.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record GuestAssessmentRequest(@NotNull @Valid AssessmentRequest assessment, boolean allowAiProcessing) { }
