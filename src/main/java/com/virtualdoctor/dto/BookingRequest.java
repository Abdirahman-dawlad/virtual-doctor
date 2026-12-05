package com.virtualdoctor.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public record BookingRequest(
        @NotNull Long doctorId,
        @NotNull @Future LocalDateTime startTime,
        @NotBlank @Size(max = 1000) String reason,
        @NotBlank String paymentMethod) {
}
