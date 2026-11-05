package com.vetassist.dto;
import jakarta.validation.Valid;import jakarta.validation.constraints.*;import java.util.List;
public record PrescriptionRequest(@Size(max=3000) String notes,@NotEmpty @Size(max=20) List<@Valid PrescriptionItemRequest> items){
 public record PrescriptionItemRequest(@NotBlank @Size(max=200) String medicineName,@NotBlank @Size(max=500) String doseInstruction,@NotBlank @Size(max=120) String route,@NotBlank @Size(max=200) String frequency,@NotBlank @Size(max=200) String duration,@Size(max=1000) String additionalInstructions,@NotNull @Min(0) @Max(3650) Integer milkWithdrawalDays,@NotNull @Min(0) @Max(3650) Integer meatWithdrawalDays){}
}
