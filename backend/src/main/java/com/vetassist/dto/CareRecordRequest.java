package com.vetassist.dto;import jakarta.validation.constraints.*;import java.time.Instant;
public record CareRecordRequest(@NotNull Long animalId,@NotBlank @Pattern(regexp="VACCINATION|DEWORMING|FOLLOW_UP|OTHER") String recordType,@NotBlank @Size(max=200) String title,@Size(max=2000) String notes,@NotNull @FutureOrPresent Instant scheduledAt){}
