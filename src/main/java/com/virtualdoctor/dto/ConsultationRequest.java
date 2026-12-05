package com.virtualdoctor.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record ConsultationRequest(
        @NotBlank @Size(max = 4000) String notes,
        @NotBlank @Size(max = 2000) String diagnosis,
        @Valid List<PrescriptionDto> prescriptions) {

    public record PrescriptionDto(
            @Size(max = 1000) String instructions,
            @NotEmpty @Valid List<ItemDto> items) {
    }

    public record ItemDto(
            @NotBlank @Size(max = 150) String medication,
            @NotBlank @Size(max = 100) String dosage,
            @NotBlank @Size(max = 100) String frequency,
            @NotNull @Min(1) @Max(365) Integer durationDays) {
    }
}
